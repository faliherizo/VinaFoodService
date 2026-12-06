package ca.vinaitsolution.vinafoodservice.menu.api;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.cout.doublure.CoutJeuEssai;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDate;
import java.util.UUID;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Simulation de scénarios de bout en bout sur PostgreSQL réel (VF-20, EF-28 ; ADR 0151, 0152) : coût de revient, cycle et scénarios
 * réels. Cycle de 7 jours commencé aujourd'hui : au dîner du jour 1, le poulet à la crème et le pouding ; au dîner du jour 2, le sauté.
 */
class SimulationsControllerTest extends IntegrationPostgres {

    private static final String CYCLES = "/api/v1/menu/cycles";
    private static final String CATALOGUES = "/api/v1/referentiels/catalogues";

    @Autowired
    private Horloge horloge;

    private CoutJeuEssai jeu;
    private String auteur;
    private String cycle;
    private String diner;
    private LocalDate aujourdhui;

    @BeforeEach
    void preparerLeCycle() throws Exception {
        jeu = new CoutJeuEssai(proprietaire()).preparer();
        aujourdhui = horloge.aujourdhui();
        auteur = Jetons.porteur(jeu.locataire, "menu.lire", "menu.ecrire", "cout.lire", "referentiel.lire", "referentiel.administrer");
        diner = valeurDesignee("menu.types-repas", "DINER");
        cycle = idCree(envoyer(post(CYCLES), auteur, "{\"siteId\": \"" + jeu.site + "\", \"nom\": \"Cycle d'essai\", \"dureeJours\": 7, "
                + "\"debut\": \"" + aujourdhui + "\"}"));
        composer(0, 1, "\"" + jeu.pouletCreme + "\", \"" + jeu.pouding + "\"");
        composer(1, 2, "\"" + jeu.saute + "\"");
    }

    private void composer(int version, int jour, String choix) throws Exception {
        envoyer(put(CYCLES + "/" + cycle + "/repas").header("If-Match", "\"" + version + "\""), auteur, "{\"jour\": " + jour
                + ", \"typeRepasId\": \"" + diner + "\", \"choix\": [" + choix + "], \"motif\": \"Essai\"}").andExpect(status().isNoContent());
    }

    private String simulations() {
        return CYCLES + "/" + cycle + "/simulations";
    }

    private String demande(String variations) {
        return "{\"date\": \"" + aujourdhui + "\", \"horizonJours\": 7, \"variations\": [" + variations + "]}";
    }

    private String scenario(String nom, String variations) {
        return "{\"nom\": \"" + nom + "\", \"date\": \"" + aujourdhui + "\", \"horizonJours\": 7, \"variations\": [" + variations + "]}";
    }

    private static String presences(int valeur) {
        return "{\"nature\": \"presences\", \"mode\": \"ABSOLU\", \"valeur\": " + valeur + "}";
    }

    private String remplacementDuPouletALaCreme() {
        return "{\"nature\": \"remplacement\", \"remplaceId\": \"" + jeu.pouletCreme + "\", \"proposeId\": \"" + jeu.saute + "\"}";
    }

    private String enregistrer(String nom, String variations) throws Exception {
        return idCree(envoyer(post(simulations()), auteur, scenario(nom, variations)));
    }

    @Test
    void doitSimulerLeScenarioSansRienEcrireEtPublierSesFacteurs() throws Exception {
        // Act
        ResultActions reponse = envoyer(post(simulations() + "/calcul"), auteur, demande(remplacementDuPouletALaCreme()));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(header().string(HttpHeaders.ETAG, "\"2\""))
                .andExpect(jsonPath("$.cycleId").value(cycle))
                .andExpect(jsonPath("$.modifiable").value(true))
                .andExpect(jsonPath("$.jours").value(7))
                .andExpect(jsonPath("$.montantsVisibles").value(true))
                .andExpect(jsonPath("$.indicateurs[*].code", hasItem("COUT_TOTAL")))
                .andExpect(jsonPath("$.mets[*].nom", hasItem("Sauté")))
                .andExpect(jsonPath("$.denrees[*].denreeId", hasItem(jeu.poulet.toString())))
                .andExpect(jsonPath("$.variations[0].nature").value("remplacement"))
                .andExpect(jsonPath("$.variations[0].proposeId").value(jeu.saute.toString()))
                .andExpect(jsonPath("$.facteurs[0].code").value("horizonJours"));
        envoyer(get(CYCLES + "/" + cycle), auteur).andExpect(header().string(HttpHeaders.ETAG, "\"2\""));
    }

    @Test
    void doitRetirerLesMontantsSansPermissionDeLireLesCouts() throws Exception {
        // Act
        ResultActions reponse = envoyer(post(simulations() + "/calcul"), Jetons.porteur(jeu.locataire, "menu.lire"), demande(presences(5)));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.montantsVisibles").value(false))
                .andExpect(jsonPath("$.indicateurs[*].code", not(hasItem("COUT_TOTAL"))))
                .andExpect(jsonPath("$.indicateurs", hasSize(3)));
    }

    @Test
    void doitRefuserDeFaireVarierUnPrixSansPermissionDeLireLesCouts() throws Exception {
        // Act
        ResultActions reponse = envoyer(post(simulations() + "/calcul"), Jetons.porteur(jeu.locataire, "menu.lire"),
                demande("{\"nature\": \"prix\", \"denreeId\": \"" + jeu.poulet + "\", \"valeur\": 10}"));

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("variations[0].nature"))
                .andExpect(jsonPath("$.erreurs[0].code").value("menu.simulation.prix-sans-cout"));
    }

    @Test
    void doitNommerLaVariationInvalide() throws Exception {
        // Act
        ResultActions reponse = envoyer(post(simulations() + "/calcul"), auteur, demande("{\"nature\": \"presences\", \"mode\": \"ABSOLU\"}"));

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("variations[0].valeur"));
    }

    @Test
    void doitRendreIntrouvableLaSimulationDUnCycleDUnAutreTenant() throws Exception {
        // Act
        ResultActions reponse = envoyer(post(simulations() + "/calcul"), Jetons.porteur(UUID.randomUUID(), "menu.lire"), demande(""));

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitRendreIntrouvableLaSimulationDUnCycleHorsDeLaPortee() throws Exception {
        // Act
        ResultActions reponse = envoyer(post(simulations() + "/calcul"), Jetons.porteurLimite(jeu.locataire, jeu.autreSite, "menu.lire"),
                demande(""));

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitEnregistrerPuisListerLesScenariosDuCycle() throws Exception {
        // Arrange
        enregistrer("Arrivée d'une équipe", presences(10));

        // Act
        ResultActions reponse = envoyer(get(simulations()), auteur);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elements[0].nom").value("Arrivée d'une équipe"))
                .andExpect(jsonPath("$.elements[0].variations").value(1))
                .andExpect(jsonPath("$.elements[0].jours").value(7));
    }

    @Test
    void doitRelireUnScenarioRecalcule() throws Exception {
        // Arrange
        String id = enregistrer("Arrivée", presences(10));

        // Act
        ResultActions reponse = envoyer(get(simulations() + "/" + id), auteur);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(header().string(HttpHeaders.ETAG, "\"2\""))
                .andExpect(jsonPath("$.scenario.id").value(id))
                .andExpect(jsonPath("$.scenario.nom").value("Arrivée"))
                .andExpect(jsonPath("$.variations[0].mode").value("ABSOLU"));
    }

    @Test
    void doitRendreIntrouvableUnScenarioInconnu() throws Exception {
        // Act
        ResultActions reponse = envoyer(get(simulations() + "/" + UUID.randomUUID()), auteur);

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitComparerDeuxScenarios() throws Exception {
        // Arrange
        String premier = enregistrer("Arrivée", presences(10));
        String second = enregistrer("Sauté", remplacementDuPouletALaCreme());

        // Act
        ResultActions reponse = envoyer(get(simulations() + "/comparaison?ids=" + premier + "," + second), auteur);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.simulations", hasSize(2)))
                .andExpect(jsonPath("$.simulations[0].scenario.nom").value("Arrivée"))
                .andExpect(jsonPath("$.simulations[1].scenario.nom").value("Sauté"));
    }

    @Test
    void doitRefuserDeComparerUnSeulScenario() throws Exception {
        // Arrange
        String seul = enregistrer("Seul", presences(10));

        // Act
        ResultActions reponse = envoyer(get(simulations() + "/comparaison?ids=" + seul), auteur);

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].code").value("menu.simulation.comparaison-invalide"));
    }

    @Test
    void doitRefuserDEnregistrerSansPermissionDEcrire() throws Exception {
        // Act
        ResultActions reponse = envoyer(post(simulations()), Jetons.porteur(jeu.locataire, "menu.lire"), scenario("Lecteur", ""));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitRefuserUnNomDeScenarioVide() throws Exception {
        // Act
        ResultActions reponse = envoyer(post(simulations()), auteur, scenario(" ", ""));

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("nom"));
    }

    @Test
    void doitAppliquerLesRemplacementsAuCycleSurLaVersionLue() throws Exception {
        // Arrange
        String id = enregistrer("Sauté au lieu du poulet", remplacementDuPouletALaCreme());

        // Act
        ResultActions reponse = envoyer(post(simulations() + "/" + id + "/application").header("If-Match", "\"2\""), auteur);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(header().string(HttpHeaders.ETAG, "\"3\""))
                .andExpect(jsonPath("$.version").value(3));
        envoyer(get(CYCLES + "/" + cycle + "/modifications"), auteur).andExpect(status().isOk())
                .andExpect(jsonPath("$.elements[*].motif", hasItem("Sauté au lieu du poulet")));
    }

    @Test
    void doitExigerLaVersionLuePourAppliquer() throws Exception {
        // Arrange
        String id = enregistrer("Sauté", remplacementDuPouletALaCreme());

        // Act
        ResultActions reponse = envoyer(post(simulations() + "/" + id + "/application"), auteur);

        // Assert
        reponse.andExpect(status().isPreconditionRequired());
    }

    @Test
    void doitRefuserDAppliquerUnScenarioSansChangement() throws Exception {
        // Arrange
        String id = enregistrer("Présences", presences(10));

        // Act
        ResultActions reponse = envoyer(post(simulations() + "/" + id + "/application").header("If-Match", "\"2\""), auteur);

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("menu.simulation.sans-changement"));
    }

    @Test
    void doitRefuserDAppliquerSansPermissionDEcrire() throws Exception {
        // Arrange
        String id = enregistrer("Sauté", remplacementDuPouletALaCreme());

        // Act
        ResultActions reponse = envoyer(post(simulations() + "/" + id + "/application").header("If-Match", "\"2\""),
                Jetons.porteur(jeu.locataire, "menu.lire"));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    private String valeurDesignee(String role, String code) throws Exception {
        String catalogue = idCree(envoyer(post(CATALOGUES), auteur, "{\"code\": \"" + role.replace('.', '-') + "\", \"libelles\": "
                + "{\"fr-CA\": \"Catalogue d'essai\"}}"));
        String valeur = idCree(envoyer(post(CATALOGUES + "/" + catalogue + "/valeurs"), auteur, "{\"code\": \"" + code
                + "\", \"libelles\": {\"fr-CA\": \"" + code + "\"}, \"effetDu\": \"2026-01-01\"}"));
        envoyer(post("/api/v1/referentiels/designations"), auteur, "{\"role\": \"" + role + "\", \"catalogueId\": \"" + catalogue + "\"}")
                .andExpect(status().isNoContent());
        return valeur;
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, String jeton) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jeton));
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, String jeton, String corps) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    private static String idCree(ResultActions reponse) throws Exception {
        return JsonPath.read(reponse.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");
    }
}
