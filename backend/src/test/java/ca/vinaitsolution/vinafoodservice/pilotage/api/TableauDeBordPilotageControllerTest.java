package ca.vinaitsolution.vinafoodservice.pilotage.api;

import ca.vinaitsolution.vinafoodservice.approvisionnement.doublure.ApprovisionnementJeuEssai;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tableaux de bord de bout en bout sur PostgreSQL réel (VF-25 ; EF-60) : production chiffrée, présences prévues, commandes, cycles
 * en validation et inventaire lus par les ports publiés, profils et portée, composition du tenant et du profil du rôle, budget
 * annoncé (VF-52).
 */
class TableauDeBordPilotageControllerTest extends IntegrationPostgres {

    private static final String TABLEAU = "/api/v1/pilotage/tableau-de-bord";

    private final LocalDate aujourdhui = LocalDate.now(ZoneOffset.UTC);
    private ApprovisionnementJeuEssai jeu;
    private String pilote;

    @BeforeEach
    void preparer() {
        jeu = new ApprovisionnementJeuEssai(proprietaire()).preparer();
        pilote = Jetons.porteur(jeu.locataire(), "pilotage.lire", "cout.lire", "prevision.lire", "approvisionnement.lire",
                "inventaire.lire", "menu.lire");
        commande("A_VALIDER", aujourdhui.plusDays(2));
        commande("ENVOYEE", aujourdhui.plusDays(1));
        commande("ENVOYEE", aujourdhui.minusDays(3));
        cycleEnValidation();
    }

    @Test
    void doitComposerLeTableauDuGestionnaireAPartirDesPortsPublies() throws Exception {
        // Act
        ResultActions reponse = lire(get(TABLEAU).param("profil", "GESTIONNAIRE"), pilote);

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$.profil").value("GESTIONNAIRE"))
                .andExpect(jsonPath("$.profils", contains("TERRAIN", "GESTIONNAIRE", "DIRECTION", "ORGANISATION")))
                .andExpect(jsonPath("$.siteId").value(nullValue()))
                .andExpect(jsonPath("$.sites", hasSize(3)))
                .andExpect(jsonPath("$.indicateurs", hasSize(9)))
                .andExpect(jsonPath("$.indicateurs[0].code").value("COUTS_SERVIS"))
                .andExpect(jsonPath("$.indicateurs[?(@.code == 'PRESENCES_PREVUES')].valeur").value(contains(20)))
                .andExpect(jsonPath("$.indicateurs[?(@.code == 'PRESENCES_PREVUES')].horizon").value(contains("JOUR")))
                .andExpect(jsonPath("$.indicateurs[?(@.code == 'COMMANDES_A_VALIDER')].valeur").value(contains(1)))
                .andExpect(jsonPath("$.indicateurs[?(@.code == 'COMMANDES_ENVOYEES')].valeur").value(contains(1)))
                .andExpect(jsonPath("$.indicateurs[?(@.code == 'CYCLES_EN_VALIDATION')].valeur").value(contains(1)))
                .andExpect(jsonPath("$.indicateurs[?(@.code == 'VALEUR_INVENTAIRE')].valeur").value(contains(0)))
                .andExpect(jsonPath("$.indicateurs[?(@.code == 'VALEUR_INVENTAIRE')].unite").value(contains("MONTANT")))
                .andExpect(jsonPath("$.indicateurs[?(@.code == 'DENREES_A_SURVEILLER')].etat").value(contains("DISPONIBLE")))
                .andExpect(jsonPath("$.indicateurs[?(@.code == 'PERTES')].facteurs[0].code").value(contains("PERTES_NON_VALORISEES")));
    }

    @Test
    void doitLimiterLeChefAuTerrainDeSonSite() throws Exception {
        // Arrange
        String chef = Jetons.porteurLimite(jeu.locataire(), jeu.cout.site, "prevision.lire", "production.lire");

        // Act
        ResultActions reponse = lire(get(TABLEAU), chef);

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$.profils", contains("TERRAIN")))
                .andExpect(jsonPath("$.siteId").value(jeu.cout.site.toString()))
                .andExpect(jsonPath("$.indicateurs[*].code", contains("PRESENCES_PREVUES")))
                .andExpect(jsonPath("$.indicateurs[0].parSite[0].nom").value("CAMP"));
        lire(get(TABLEAU).param("profil", "DIRECTION"), chef).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].code").value("pilotage.tableau.profil-non-offert"));
        lire(get(TABLEAU).param("siteId", jeu.cout.autreSite.toString()), chef).andExpect(status().isNotFound());
    }

    @Test
    void doitSuivreLaCompositionRetenueParLeTenant() throws Exception {
        // Arrange
        String administrateur = Jetons.porteur(jeu.locataire(), "configuration.administrer");
        mvc.perform(post("/api/v1/configuration/tableau-de-bord").header(HttpHeaders.AUTHORIZATION, administrateur)
                .contentType(MediaType.APPLICATION_JSON).content("{\"indicateurs\": [\"CYCLES_EN_VALIDATION\", \"COMMANDES_A_VALIDER\"]}"))
                .andExpect(status().isNoContent());

        // Act
        ResultActions reponse = lire(get(TABLEAU).param("profil", "DIRECTION"), pilote);

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$.periodeComparee.debut").value(aujourdhui.withDayOfMonth(1).minusMonths(1).toString()))
                .andExpect(jsonPath("$.indicateurs[*].code", contains("CYCLES_EN_VALIDATION", "COMMANDES_A_VALIDER")))
                .andExpect(jsonPath("$.indicateurs[0].periodeComparee").value(nullValue()));
    }

    @Test
    void doitComposerLeTableauDuProfilDuRoleEtAnnoncerLeBudget() throws Exception {
        // Arrange
        String administrateur = Jetons.porteur(jeu.locataire(), "configuration.administrer");
        String budgetaire = Jetons.porteur(jeu.locataire(), "menu.lire", "finance.budget.lire");
        String roles = "[\"" + roleDe("pilotage.lire", "cout.lire", "prevision.lire", "approvisionnement.lire", "inventaire.lire", "menu.lire")
                + "\", \"" + roleDe("menu.lire", "finance.budget.lire") + "\"]";
        mvc.perform(post("/api/v1/configuration/tableau-de-bord/profils").header(HttpHeaders.AUTHORIZATION, administrateur)
                .contentType(MediaType.APPLICATION_JSON).content("{\"nom\": \"Direction\", \"priorite\": 1, \"roles\": " + roles
                        + ", \"indicateurs\": [\"BUDGET\", \"CYCLES_EN_VALIDATION\"]}")).andExpect(status().isCreated());

        // Act
        ResultActions reponse = lire(get(TABLEAU).param("profil", "GESTIONNAIRE"), pilote);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.composition").value("Direction"))
                .andExpect(jsonPath("$.indicateurs[*].code", contains("BUDGET", "CYCLES_EN_VALIDATION")))
                .andExpect(jsonPath("$.indicateurs[0].etat").value("INDISPONIBLE"))
                .andExpect(jsonPath("$.indicateurs[0].motif").value("pilotage.indicateur.non-permis"))
                .andExpect(jsonPath("$.indicateurs[0].unite").value("POURCENTAGE"))
                .andExpect(jsonPath("$.indicateurs[1].valeur").value(1));
        lire(get(TABLEAU), budgetaire).andExpect(status().isOk())
                .andExpect(jsonPath("$.indicateurs[0].motif").value("pilotage.indicateur.budget-absent"));
        lire(get(TABLEAU), Jetons.porteur(jeu.locataire(), "menu.lire")).andExpect(jsonPath("$.composition").value(nullValue()))
                .andExpect(jsonPath("$.indicateurs[*].code", contains("CYCLES_EN_VALIDATION")));
    }

    @Test
    void doitRendreUnTableauVideSansLectureEtRefuserLesDemandesInvalides() throws Exception {
        // Act
        ResultActions vide = lire(get(TABLEAU), Jetons.porteur(jeu.locataire(), "catalogue.lire"));

        // Assert
        vide.andExpect(status().isOk()).andExpect(jsonPath("$.profil").value(nullValue()))
                .andExpect(jsonPath("$.indicateurs", hasSize(0)));
        lire(get(TABLEAU).param("profil", "CUISINE"), pilote).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].champ").value("profil"));
        lire(get(TABLEAU).param("profil", "ORGANISATION").param("siteId", jeu.cout.site.toString()), pilote)
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("siteId"));
        lire(get(TABLEAU).param("siteId", UUID.randomUUID().toString()), pilote).andExpect(status().isNotFound());
        mvc.perform(get(TABLEAU)).andExpect(status().isUnauthorized());
    }

    @Test
    void doitIsolerLesTenants() throws Exception {
        // Arrange
        ApprovisionnementJeuEssai autre = new ApprovisionnementJeuEssai(proprietaire()).preparer();
        commande(autre, "ENVOYEE", aujourdhui.minusDays(3));
        String autreTenant = Jetons.porteur(autre.locataire(), "approvisionnement.lire");

        // Act
        ResultActions reponse = lire(get(TABLEAU).param("profil", "TERRAIN").param("siteId", autre.cout.site.toString()), autreTenant);

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$.indicateurs[*].code", containsInAnyOrder("COMMANDES_A_VALIDER", "COMMANDES_ENVOYEES")))
                .andExpect(jsonPath("$.indicateurs[*].valeur", contains(0, 0)));
    }

    private void commande(String etat, LocalDate livraison) {
        commande(jeu, etat, livraison);
    }

    /** Commande du site du jeu ; une commande envoyée déjà livrée ne compte plus. */
    private void commande(ApprovisionnementJeuEssai cible, String etat, LocalDate livraison) {
        proprietaire().sql("""
                INSERT INTO approvisionnement.commande (locataire_id, id, numero, site_id, fournisseur_id, periode_du, periode_au,
                       livraison_le, etat, version, prepare_par, prepare_le, modifie_par, modifie_le, envoyee_le)
                VALUES (:t, gen_random_uuid(), :numero, :site, :fournisseur, :livraison, :livraison, :livraison, :etat, 1, 'essai', now(),
                        'essai', now(), CASE WHEN :etat = 'ENVOYEE' THEN now() END)
                """).param("t", cible.locataire()).param("numero", "C-" + UUID.randomUUID().toString().substring(0, 8))
                .param("site", cible.cout.site).param("fournisseur", cible.cout.nord).param("livraison", livraison).param("etat", etat)
                .update();
    }

    private void cycleEnValidation() {
        proprietaire().sql("""
                INSERT INTO menu.cycle_menus (locataire_id, id, site_id, nom, duree_jours, debut, etat, version, modifie_par, modifie_le,
                                              soumis_par, soumis_le)
                VALUES (:t, gen_random_uuid(), :s, 'Cycle soumis', 7, :debut, 'EN_VALIDATION', 1, 'essai', now(), 'essai', now())
                """).param("t", jeu.locataire()).param("s", jeu.cout.site).param("debut", aujourdhui.plusDays(14)).update();
    }

    /** Rôle de test que l'outillage des jetons attribue au sujet de ces permissions. */
    private String roleDe(String... permissions) {
        return proprietaire().sql("SELECT id::text FROM identite.role WHERE locataire_id = :l AND code = :c")
                .param("l", jeu.locataire()).param("c", "r-" + Jetons.sujet(permissions).substring(5)).query(String.class).single();
    }

    private ResultActions lire(MockHttpServletRequestBuilder requete, String jeton) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jeton));
    }
}
