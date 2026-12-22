package ca.vinaitsolution.vinafoodservice.pilotage.api;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.api.ScenarioSurveillance;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire.EnregistrerMouvementGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.EmettreAvisAlertesCommande;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.gestionnaire.EmettreAvisAlertesGestionnaire;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Abonnements et avis d'alertes de bout en bout sur PostgreSQL réel (VF-50, ADR 0178) : mon abonnement, validation et portée,
 * abonnements des rôles, émission sous les permissions résolues de chaque abonné, sans doublon, mes avis et leur lecture.
 */
class AbonnementsAlertesControllerTest extends IntegrationPostgres {

    private static final String ALERTES = "/api/v1/pilotage/alertes";
    private static final String MOI = ALERTES + "/abonnements/moi";
    private static final String ROLES = ALERTES + "/abonnements/roles";
    private static final String AVIS = ALERTES + "/avis";
    private static final String[] LECTURES = {"inventaire.lire", "production.lire", "pilotage.lire"};

    @Autowired
    private EnregistrerMouvementGestionnaire entrees;
    @Autowired
    private EmettreAvisAlertesGestionnaire emission;
    @Autowired
    private Horloge horloge;
    private ScenarioSurveillance scenario;
    private LocalDate aujourdhui;
    private Instant le;
    private String lecteur;
    private String configurateur;

    @BeforeEach
    void monterLeTenant() throws Exception {
        le = horloge.maintenant().minus(1, ChronoUnit.HOURS);
        aujourdhui = horloge.aujourdhui();
        scenario = new ScenarioSurveillance(mvc, entrees).monter(le);
        lecteur = Jetons.porteur(scenario.locataire(), LECTURES);
        configurateur = Jetons.porteur(scenario.locataire(), "pilotage.alertes.configurer");
    }

    @Test
    void doitProposerMesSitesEtTypes() throws Exception {
        // Act
        ResultActions propose = lire(MOI, lecteur);

        // Assert
        propose.andExpect(status().isOk()).andExpect(jsonPath("$.cibles", hasSize(0)))
                .andExpect(jsonPath("$.sites[0].id").value(scenario.site()))
                .andExpect(jsonPath("$.sites[0].types", hasItem("DATE_LIMITE")));
    }

    @Test
    void doitRemplacerMonAbonnement() throws Exception {
        // Act
        ResultActions remplace = envoyer(put(MOI), lecteur, "{\"cibles\": [{\"type\": \"DATE_LIMITE\"}, {\"siteId\": \"" + scenario.site()
                + "\", \"type\": \"SURPLUS\"}]}");

        // Assert
        remplace.andExpect(status().isNoContent());
        lire(MOI, lecteur).andExpect(jsonPath("$.cibles[*].type", contains("DATE_LIMITE", "SURPLUS")))
                .andExpect(jsonPath("$.cibles[0].siteId").value(nullValue()))
                .andExpect(jsonPath("$.cibles[1].siteId").value(scenario.site()));
    }

    @Test
    void doitMeDesabonnerParUnCorpsVide() throws Exception {
        // Arrange
        abonnerALaDateLimite();

        // Act
        ResultActions desabonne = envoyer(put(MOI), lecteur, "");

        // Assert
        desabonne.andExpect(status().isNoContent());
        lire(MOI, lecteur).andExpect(jsonPath("$.cibles", hasSize(0)));
    }

    @Test
    void doitRendreIntrouvableUnSiteHorsPortee() throws Exception {
        // Act
        ResultActions horsPortee = envoyer(put(MOI), lecteur, "{\"cibles\": [{\"siteId\": \"" + UUID.randomUUID() + "\", \"type\": \"SURPLUS\"}]}");

        // Assert
        horsPortee.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("pilotage.site.introuvable"));
    }

    @Test
    void doitRefuserParChampUnTypeInconnuAbsentOuEnDouble() throws Exception {
        // Act
        ResultActions invalide = envoyer(put(MOI), lecteur, "{\"cibles\": [{\"type\": \"INCONNU\"}, {}, {\"type\": \"ECART\"}, "
                + "{\"type\": \"ECART\"}]}");

        // Assert
        invalide.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[*].champ", contains("cibles[0].type", "cibles[1].type", "cibles[3]")));
    }

    @Test
    void doitRefuserUnTypeDontLaSourceEstFermee() throws Exception {
        // Act
        ResultActions illisible = envoyer(put(MOI), configurateur, "{\"cibles\": [{\"type\": \"SURPLUS\"}]}");

        // Assert
        illisible.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].code").value("pilotage.abonnement.type-illisible"));
    }

    @Test
    void doitAviserUneAlerteNouvelleAvecSonLienVersLaListeFiltree() throws Exception {
        // Arrange
        scenario.lot("3", aujourdhui.minusDays(1), le);
        abonnerALaDateLimite();

        // Act
        int premier = emettre();

        // Assert
        assertThat(premier).isEqualTo(1);
        lire(AVIS, lecteur).andExpect(status().isOk())
                .andExpect(jsonPath("$.nonLus").value(1))
                .andExpect(jsonPath("$.avis.total").value(1))
                .andExpect(jsonPath("$.avis.elements[0].type").value("DATE_LIMITE"))
                .andExpect(jsonPath("$.avis.elements[0].siteId").value(scenario.site()))
                .andExpect(jsonPath("$.avis.elements[0].lien").value("/alertes?site=" + scenario.site() + "&type=DATE_LIMITE"))
                .andExpect(jsonPath("$.avis.elements[0].lu").value(false));
    }

    @Test
    void doitNAviserQuUneFoisLaMemeAlerte() throws Exception {
        // Arrange
        scenario.lot("3", aujourdhui.minusDays(1), le);
        abonnerALaDateLimite();
        emettre();

        // Act
        int second = emettre();

        // Assert
        assertThat(second).isZero();
        lire(AVIS, lecteur).andExpect(jsonPath("$.avis.total").value(1));
    }

    @Test
    void doitMarquerLuMonAvis() throws Exception {
        // Arrange
        String id = premierAvis();

        // Act
        ResultActions lecture = envoyer(post(AVIS + "/" + id + "/lecture"), lecteur, "");

        // Assert
        lecture.andExpect(status().isNoContent());
        lire(AVIS, lecteur).andExpect(jsonPath("$.nonLus").value(0)).andExpect(jsonPath("$.avis.elements[0].lu").value(true));
    }

    @Test
    void doitAccepterDeNouveauLaLectureDUnAvisDejaLu() throws Exception {
        // Arrange
        String id = premierAvis();
        envoyer(post(AVIS + "/" + id + "/lecture"), lecteur, "").andExpect(status().isNoContent());

        // Act
        ResultActions relecture = envoyer(post(AVIS + "/" + id + "/lecture"), lecteur, "");

        // Assert
        relecture.andExpect(status().isNoContent());
    }

    @Test
    void doitCompterMesAvisNonLusPourLEnTeteEtLeRemettreAZeroApresLecture() throws Exception {
        // Arrange
        String id = premierAvis();
        ResultActions avant = lire(AVIS + "/non-lus", lecteur);

        // Act
        envoyer(post(AVIS + "/" + id + "/lecture"), lecteur, "").andExpect(status().isNoContent());

        // Assert
        avant.andExpect(status().isOk()).andExpect(jsonPath("$.nonLus").value(1)).andExpect(jsonPath("$.*", hasSize(1)));
        lire(AVIS + "/non-lus", lecteur).andExpect(jsonPath("$.nonLus").value(0));
        lire(AVIS + "/non-lus", configurateur).andExpect(status().isOk()).andExpect(jsonPath("$.nonLus").value(0));
        lire(AVIS + "/non-lus", Jetons.porteur(UUID.randomUUID(), LECTURES)).andExpect(jsonPath("$.nonLus").value(0));
    }

    @Test
    void doitRendreIntrouvableLAvisDAutrui() throws Exception {
        // Arrange
        String id = premierAvis();

        // Act
        ResultActions lecture = envoyer(post(AVIS + "/" + id + "/lecture"), configurateur, "");

        // Assert
        lecture.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("pilotage.avis.introuvable"));
        lire(AVIS, lecteur).andExpect(jsonPath("$.nonLus").value(1));
    }

    @Test
    void doitTaireUneAlerteDejaAccusee() throws Exception {
        // Arrange
        scenario.lot("3", aujourdhui.minusDays(1), le);
        String cle = JsonPath.read(lire(ALERTES + "?type=DATE_LIMITE", lecteur).andReturn().getResponse().getContentAsString(),
                "$.alertes.elements[0].cle");
        envoyer(post(ALERTES + "/accuses"), lecteur, "{\"cle\": \"" + cle + "\", \"siteId\": \"" + scenario.site() + "\", \"etat\": \"VUE\"}")
                .andExpect(status().isNoContent());
        abonnerALaDateLimite();

        // Act
        int ajoutes = emettre();

        // Assert
        assertThat(ajoutes).isZero();
    }

    @Test
    void doitAbonnerUnRoleDontChaqueMembreEstAviseSousSesPermissions() throws Exception {
        // Arrange
        scenario.lot("3", aujourdhui.minusDays(1), le);
        String role = roleDe(LECTURES);
        lire(ROLES, configurateur).andExpect(status().isOk()).andExpect(jsonPath("$.roles[*].id", hasItem(role)))
                .andExpect(jsonPath("$.sites[0].id").value(scenario.site()));

        // Act
        ResultActions remplace = envoyer(put(ROLES + "/" + role), configurateur, "{\"cibles\": [{\"type\": \"DATE_LIMITE\"}]}");

        // Assert
        remplace.andExpect(status().isNoContent());
        lire(ROLES, configurateur).andExpect(jsonPath("$.roles[?(@.id == '" + role + "')].cibles[0].type", contains("DATE_LIMITE")));
        assertThat(emettre()).isEqualTo(1);
        lire(AVIS, lecteur).andExpect(jsonPath("$.nonLus").value(1));
        assertThat(proprietaire().sql("SELECT count(*) FROM audit.entree_journal_configuration WHERE locataire_id = :l "
                + "AND domaine = 'pilotage.alertes.abonnements' AND objet = :o").param("l", scenario.locataire()).param("o", role)
                .query(Long.class).single()).isEqualTo(1);
    }

    @Test
    void doitRefuserLesAbonnementsDeRoleSansLaPermissionDeConfigurer() throws Exception {
        // Act
        ResultActions sansPermission = lire(ROLES, lecteur);

        // Assert
        sansPermission.andExpect(status().isForbidden());
    }

    @Test
    void doitRefuserLesAbonnementsDeRoleAUneConfigurationLimiteeAUnSite() throws Exception {
        // Arrange
        String role = roleDe(LECTURES);
        String limite = Jetons.porteurLimite(scenario.locataire(), UUID.fromString(scenario.site()), "pilotage.alertes.configurer");

        // Act
        ResultActions horsPortee = envoyer(put(ROLES + "/" + role), limite, "{\"cibles\": []}");

        // Assert
        horsPortee.andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("pilotage.alertes.hors-portee"));
    }

    @Test
    void doitRendreIntrouvableUnRoleInconnu() throws Exception {
        // Act
        ResultActions inconnu = envoyer(put(ROLES + "/" + UUID.randomUUID()), configurateur, "{\"cibles\": []}");

        // Assert
        inconnu.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("pilotage.abonnement.role-introuvable"));
    }

    @Test
    void doitIsolerLesAvisDUnAutreTenant() throws Exception {
        // Arrange
        String id = premierAvis();
        String ailleurs = Jetons.porteur(UUID.randomUUID(), LECTURES);

        // Act
        ResultActions lecture = envoyer(post(AVIS + "/" + id + "/lecture"), ailleurs, "");

        // Assert
        lecture.andExpect(status().isNotFound());
        lire(AVIS, ailleurs).andExpect(status().isOk()).andExpect(jsonPath("$.avis.total").value(0));
    }

    private void abonnerALaDateLimite() throws Exception {
        envoyer(put(MOI), lecteur, "{\"cibles\": [{\"type\": \"DATE_LIMITE\"}]}").andExpect(status().isNoContent());
    }

    /** Lot périmé au camp, abonnement du lecteur à la date limite, émission : l'identifiant de son unique avis. */
    private String premierAvis() throws Exception {
        scenario.lot("3", aujourdhui.minusDays(1), le);
        abonnerALaDateLimite();
        emettre();
        return JsonPath.read(lire(AVIS, lecteur).andReturn().getResponse().getContentAsString(), "$.avis.elements[0].id");
    }

    private int emettre() {
        return emission.traiter(new EmettreAvisAlertesCommande(new LocataireId(scenario.locataire())));
    }

    /** Rôle de test que l'outillage des jetons attribue au sujet de ces permissions. */
    private String roleDe(String... permissions) {
        return proprietaire().sql("SELECT id::text FROM identite.role WHERE locataire_id = :l AND code = :c")
                .param("l", scenario.locataire()).param("c", "r-" + Jetons.sujet(permissions).substring(5)).query(String.class).single();
    }

    private ResultActions lire(String route, String jeton) throws Exception {
        return mvc.perform(get(route).header(HttpHeaders.AUTHORIZATION, jeton));
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, String jeton,
                                  String corps) throws Exception {
        return scenario.envoyer(requete, jeton, corps);
    }
}
