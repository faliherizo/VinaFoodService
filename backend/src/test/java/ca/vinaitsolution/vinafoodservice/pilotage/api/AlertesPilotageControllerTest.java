package ca.vinaitsolution.vinafoodservice.pilotage.api;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.inventaire.api.ScenarioSurveillance;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire.EnregistrerMouvementGestionnaire;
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

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Alertes métier de bout en bout sur PostgreSQL réel (VF-14, EF-47) : lots, congélation, surplus, stock critique et écart lus par
 * les ports publiés, paramètres versionnés du tenant, accusés, portée et isolation, indicateur du tableau de bord.
 */
class AlertesPilotageControllerTest extends IntegrationPostgres {

    private static final String ALERTES = "/api/v1/pilotage/alertes";
    private static final String PARAMETRES = ALERTES + "/parametres";

    @Autowired
    private EnregistrerMouvementGestionnaire entrees;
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
        lecteur = Jetons.porteur(scenario.locataire(), "inventaire.lire", "production.lire", "pilotage.lire");
        configurateur = Jetons.porteur(scenario.locataire(), "pilotage.alertes.configurer");
    }

    @Test
    void doitListerLesAlertesDeChaqueSourceAvecLeursFacteursEtLeurLien() throws Exception {
        // Arrange
        scenario.lot("3", aujourdhui.minusDays(1), le);
        scenario.lot("5", aujourdhui.plusDays(2), le);
        scenario.surplus(proprietaire(), "6", aujourdhui, aujourdhui.plusDays(1));
        scenario.congeler("2", aujourdhui.minusDays(6));
        remplacer("\"0\"", "{\"reglages\": [], \"niveaux\": [{\"denreeId\": \"" + scenario.farine() + "\", \"quantite\": 1000}]}")
                .andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"1\""));

        // Act
        ResultActions reponse = lire(get(ALERTES), lecteur);

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$.indisponibles", hasSize(0)))
                .andExpect(jsonPath("$.sites[*].id", contains(scenario.site())))
                .andExpect(jsonPath("$.alertes.elements[*].type", hasItems("UTILISER_EN_PRIORITE", "DATE_LIMITE", "SURPLUS",
                        "INVENTAIRE_CRITIQUE")))
                .andExpect(jsonPath("$.alertes.elements[0].gravite").value("CRITIQUE"))
                .andExpect(jsonPath("$.alertes.elements[0].etat").value("NOUVELLE"))
                .andExpect(jsonPath("$.alertes.elements[?(@.type == 'SURPLUS')].lien.ecran", contains("REGISTRE_SURPLUS")))
                .andExpect(jsonPath("$.alertes.elements[?(@.type == 'SURPLUS')].objet.nom", contains("Pâté chinois")))
                .andExpect(jsonPath("$.alertes.elements[?(@.objet.nature == 'CONGELATION')].lien.ecran",
                        contains("REGISTRE_CONGELATION")))
                .andExpect(jsonPath("$.alertes.elements[?(@.type == 'INVENTAIRE_CRITIQUE')].facteurs[*].code",
                        hasItem("NIVEAU_CRITIQUE")))
                .andExpect(jsonPath("$.alertes.elements[?(@.type == 'UTILISER_EN_PRIORITE')].objet.nom", hasItem("Farine tout usage")));
    }

    @Test
    void doitSignalerUnEcartDInventaireCompteSignificatif() throws Exception {
        // Arrange
        scenario.compter("20");

        // Act
        ResultActions reponse = lire(get(ALERTES).param("type", "ECART"), lecteur);

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$.alertes.total").value(1))
                .andExpect(jsonPath("$.alertes.elements[0].gravite").value("CRITIQUE"))
                .andExpect(jsonPath("$.alertes.elements[0].objet.nature").value("DENREE"))
                .andExpect(jsonPath("$.alertes.elements[0].lien.ecran").value("INVENTAIRE"))
                .andExpect(jsonPath("$.alertes.elements[0].facteurs[0].code").value("ECART_POURCENTAGE"))
                .andExpect(jsonPath("$.alertes.elements[0].facteurs[0].valeur").value("-20"));
    }

    @Test
    void doitTaireCeQuiResteSousLesSeuilsDuTenant() throws Exception {
        // Arrange
        scenario.congeler("2", aujourdhui);
        scenario.compter("24");

        // Act
        ResultActions reponse = lire(get(ALERTES), lecteur);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.alertes.total").value(0));
    }

    @Test
    void doitAccuserUneAlerteVuePuisTraiteeAvecMotif() throws Exception {
        // Arrange
        scenario.lot("3", aujourdhui.minusDays(1), le);
        String cle = JsonPath.read(lire(get(ALERTES), lecteur).andReturn().getResponse().getContentAsString(), "$.alertes.elements[0].cle");
        accuser(cle, "VUE", null).andExpect(status().isNoContent());

        // Act
        ResultActions traitee = accuser(cle, "TRAITEE", "Jeté au compost");

        // Assert
        traitee.andExpect(status().isNoContent());
        lire(get(ALERTES), lecteur).andExpect(jsonPath("$.alertes.total").value(0));
        lire(get(ALERTES).param("etat", "TRAITEE"), lecteur).andExpect(jsonPath("$.alertes.elements[0].etat").value("TRAITEE"));
    }

    @Test
    void doitRefuserUnAccuseInvalideOuIntrouvable() throws Exception {
        // Act
        ResultActions sansMotif = accuser("DATE_LIMITE:LOT:x:y", "TRAITEE", null);

        // Assert
        sansMotif.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].code").value("pilotage.alerte.motif-requis"));
        accuser("DATE_LIMITE:LOT:x:y", "VUE", null).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("pilotage.alerte.introuvable"));
        scenario.envoyer(post(ALERTES + "/accuses"), lecteur, "{}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[*].champ", contains("cle", "siteId", "etat")));
    }

    @Test
    void doitLireEtRemplacerLesParametresSurLaVersionLue() throws Exception {
        // Arrange
        remplacer("\"0\"", "{\"reglages\": [{\"type\": \"DATE_LIMITE\", \"actif\": false, \"seuil\": 5}], \"niveaux\": [{\"denreeId\": \""
                + scenario.farine() + "\", \"siteId\": \"" + scenario.site() + "\", \"quantite\": 12.5}]}").andExpect(status().isNoContent());

        // Act
        ResultActions reponse = lire(get(PARAMETRES), configurateur);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(header().string(HttpHeaders.ETAG, "\"1\""))
                .andExpect(jsonPath("$.version").value(1))
                .andExpect(jsonPath("$.reglages", hasSize(7)))
                .andExpect(jsonPath("$.reglages[?(@.type == 'BUDGET')].unite", contains("POURCENTAGE")))
                .andExpect(jsonPath("$.reglages[?(@.type == 'DATE_LIMITE')].actif", contains(false)))
                .andExpect(jsonPath("$.reglages[?(@.type == 'DATE_LIMITE')].seuil", contains(5)))
                .andExpect(jsonPath("$.reglages[?(@.type == 'DATE_LIMITE')].unite", contains("JOURS")))
                .andExpect(jsonPath("$.niveaux[0].nomDenree").value("Farine tout usage"))
                .andExpect(jsonPath("$.niveaux[0].unitePrincipaleId").value(scenario.kg()))
                .andExpect(jsonPath("$.niveaux[0].siteId").value(scenario.site()))
                .andExpect(jsonPath("$.niveaux[0].quantite").value(12.5));
    }

    @Test
    void doitRefuserUnRemplacementAveugleDepasseInvalideOuHorsPortee() throws Exception {
        // Arrange
        String vide = "{\"reglages\": [], \"niveaux\": []}";
        remplacer("\"0\"", vide).andExpect(status().isNoContent());

        // Act
        ResultActions depasse = remplacer("\"0\"", vide);

        // Assert
        depasse.andExpect(status().isConflict());
        mvc.perform(put(PARAMETRES).header(HttpHeaders.AUTHORIZATION, configurateur).contentType("application/json").content(vide))
                .andExpect(status().isPreconditionRequired());
        remplacer("\"1\"", "{\"reglages\": [{\"type\": \"SURPLUS\", \"actif\": true, \"seuil\": 0}], \"niveaux\": [{\"denreeId\": \""
                + UUID.randomUUID() + "\", \"quantite\": 1}]}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[*].champ", contains("reglages[0].seuil", "niveaux[0].denreeId")));
        scenario.envoyer(put(PARAMETRES).header(HttpHeaders.IF_MATCH, "\"1\""), Jetons.porteurLimite(scenario.locataire(),
                UUID.fromString(scenario.site()), "pilotage.alertes.configurer"), vide).andExpect(status().isForbidden());
        lire(get(PARAMETRES), lecteur).andExpect(status().isForbidden());
    }

    @Test
    void doitProposerLesDenreesDuCatalogueAQuiConfigureLesAlertes() throws Exception {
        // Arrange
        String texte = "farine";

        // Act
        ResultActions reponse = lire(get(ALERTES + "/denrees").param("texte", texte), configurateur);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(scenario.farine()))
                .andExpect(jsonPath("$[0].nom").value("Farine tout usage"))
                .andExpect(jsonPath("$[0].unitePrincipaleId").value(scenario.kg()));
        lire(get(ALERTES + "/denrees").param("texte", "f"), configurateur).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].code").value("pilotage.alertes.texte-invalide"));
        lire(get(ALERTES + "/denrees").param("texte", "farine"), lecteur).andExpect(status().isForbidden());
    }

    @Test
    void doitLimiterLesAlertesALaPorteeEtAuTenant() throws Exception {
        // Arrange
        scenario.lot("3", aujourdhui.minusDays(1), le);
        String productionSeule = Jetons.porteur(scenario.locataire(), "production.lire");
        String autreTenant = Jetons.porteur(UUID.randomUUID(), "inventaire.lire", "production.lire");

        // Act
        ResultActions reponse = lire(get(ALERTES), productionSeule);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.alertes.total").value(0));
        lire(get(ALERTES), autreTenant).andExpect(status().isOk()).andExpect(jsonPath("$.alertes.total").value(0));
        lire(get(ALERTES).param("siteId", scenario.site()), autreTenant).andExpect(status().isNotFound());
        lire(get(ALERTES).param("gravite", "GRAVE"), lecteur).andExpect(status().isBadRequest());
        mvc.perform(get(ALERTES)).andExpect(status().isUnauthorized());
    }

    @Test
    void doitCompterLesAlertesActivesAuTableauDeBord() throws Exception {
        // Arrange
        scenario.lot("3", aujourdhui.minusDays(1), le);

        // Act
        ResultActions reponse = lire(get("/api/v1/pilotage/tableau-de-bord"), lecteur);

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$.indicateurs[?(@.code == 'ALERTES')].valeur", contains(1)))
                .andExpect(jsonPath("$.indicateurs[?(@.code == 'ALERTES')].facteurs[0].code", contains("CRITIQUE")));
    }

    private ResultActions lire(MockHttpServletRequestBuilder requete, String jeton)
            throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jeton));
    }

    private ResultActions remplacer(String version, String corps) throws Exception {
        return scenario.envoyer(put(PARAMETRES).header(HttpHeaders.IF_MATCH, version), configurateur, corps);
    }

    private ResultActions accuser(String cle, String etat, String motif) throws Exception {
        return scenario.envoyer(post(ALERTES + "/accuses"), lecteur, "{\"cle\": \"" + cle + "\", \"siteId\": \"" + scenario.site()
                + "\", \"etat\": \"" + etat + "\"" + (motif == null ? "" : ", \"motif\": \"" + motif + "\"") + "}");
    }
}
