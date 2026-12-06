package ca.vinaitsolution.vinafoodservice.inventaire.api;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire.EnregistrerMouvementGestionnaire;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.ResultActions;

import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Prise d'inventaire de bout en bout sur PostgreSQL : comptage à l'aveugle, écart hors seuil à confirmer, terminaison (VF-11). */
class PrisesInventaireControllerTest extends IntegrationPostgres {

    private static final String PRISES = ScenarioInventaire.INVENTAIRE + "/prises/";

    @Autowired
    private EnregistrerMouvementGestionnaire entrees;
    @Autowired
    private Horloge horloge;
    private ScenarioInventaire scenario;
    private String site;

    @BeforeEach
    void monterLeTenant() throws Exception {
        scenario = new ScenarioInventaire(mvc, entrees).monter(horloge.maintenant().minus(1, ChronoUnit.HOURS));
        site = ScenarioInventaire.INVENTAIRE + "/sites/" + scenario.site;
    }

    @Test
    void doitCommencerUnePriseSurLesDenreesDuSite() throws Exception {
        // Act
        ResultActions reponse = commencer();

        // Assert
        String prise = ScenarioInventaire.idCree(reponse.andExpect(header().string(HttpHeaders.LOCATION, startsWith(PRISES))));
        scenario.envoyer(get(PRISES + prise)).andExpect(status().isOk()).andExpect(jsonPath("$.etat").value("EN_COURS"))
                .andExpect(jsonPath("$.aCompter").value(1)).andExpect(jsonPath("$.comptees").value(0))
                .andExpect(jsonPath("$.comptageAveugle").value(true));
        scenario.envoyer(get(site)).andExpect(jsonPath("$.priseEnCours.id").value(prise));
        scenario.envoyer(get(site + "/prises")).andExpect(jsonPath("$.elements[0].id").value(prise));
        scenario.envoyer(get(PRISES + prise + "/lignes")).andExpect(status().isOk())
                .andExpect(jsonPath("$.elements[0].nom").value("Farine tout usage"))
                .andExpect(jsonPath("$.elements[0].theorique").doesNotExist());
    }

    @Test
    void doitRefuserUneSecondePriseEnCours() throws Exception {
        // Arrange
        commencer().andExpect(status().isCreated());

        // Act
        ResultActions seconde = commencer();

        // Assert
        seconde.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("inventaire.prise.deja-en-cours"));
    }

    @Test
    void doitRefuserUnePeriodiciteQuiNEstPasEncoreEnVigueur() throws Exception {
        // Arrange
        String aVenir = scenario.valeur(scenario.periodicites, "MENSUELLE", "2099-01-01");

        // Act
        ResultActions reponse = scenario.envoyer(post(site + "/prises"), "{\"periodiciteId\": \"" + aVenir + "\"}");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("periodiciteId"))
                .andExpect(jsonPath("$.erreurs[0].code").value("inventaire.periodicite.inconnue"));
    }

    @Test
    void doitRefuserUnePeriodiciteInconnue() throws Exception {
        // Act
        ResultActions inconnue = scenario.envoyer(post(site + "/prises"), "{\"periodiciteId\": \"" + UUID.randomUUID() + "\"}");

        // Assert
        inconnue.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("periodiciteId"))
                .andExpect(jsonPath("$.erreurs[0].code").value("inventaire.periodicite.inconnue"));
    }

    @Test
    void doitConfirmerUnEcartHorsSeuilAvantDeTerminerPuisAjusterLeJournal() throws Exception {
        // Arrange
        String prise = ScenarioInventaire.idCree(commencer());
        String ligne = PRISES + prise + "/lignes/" + scenario.farine;
        scenario.envoyer(put(ligne), "{\"quantite\": 1, \"uniteId\": \"" + scenario.sac + "\"}").andExpect(status().isOk())
                .andExpect(jsonPath("$.aConfirmer").value(true)).andExpect(jsonPath("$.theorique").value(25.0))
                .andExpect(jsonPath("$.ecart").value(-5.0));
        scenario.envoyer(post(PRISES + prise + "/terminer")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("inventaire.prise.ecarts-a-confirmer"));
        scenario.envoyer(put(ligne), "{\"quantite\": 20, \"uniteId\": \"" + scenario.kg + "\", \"confirme\": true}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.aConfirmer").value(false));

        // Act
        ResultActions terminee = scenario.envoyer(post(PRISES + prise + "/terminer"));

        // Assert
        terminee.andExpect(status().isOk()).andExpect(jsonPath("$.etat").value("TERMINEE"));
        scenario.envoyer(get(site + "/mouvements")).andExpect(jsonPath("$.elements[0].nature").value("AJUSTEMENT"))
                .andExpect(jsonPath("$.elements[0].quantite").value(-5.0))
                .andExpect(jsonPath("$.elements[0].origine.type").value("PRISE"))
                .andExpect(jsonPath("$.elements[0].origine.id").value(prise));
        scenario.envoyer(get(site)).andExpect(jsonPath("$.dernierePrise.id").value(prise))
                .andExpect(jsonPath("$.dernierePrise.ecartValeur").value(-9.0)).andExpect(jsonPath("$.priseEnCours").doesNotExist());
        scenario.envoyer(get(site + "/denrees")).andExpect(jsonPath("$.elements[0].theorique").value(20.0))
                .andExpect(jsonPath("$.elements[0].dernierComptage.quantite").value(20.0));
        scenario.envoyer(put(ligne), "{\"quantite\": 2, \"uniteId\": \"" + scenario.kg + "\"}").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("inventaire.prise.terminee"));
    }

    @Test
    void doitRefuserDeTerminerSansAucunComptage() throws Exception {
        // Arrange
        String prise = ScenarioInventaire.idCree(commencer());

        // Act
        ResultActions reponse = scenario.envoyer(post(PRISES + prise + "/terminer"));

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("inventaire.prise.aucun-comptage"));
    }

    @Test
    void doitRefuserUnComptageNegatif() throws Exception {
        // Arrange
        String prise = ScenarioInventaire.idCree(commencer());

        // Act
        ResultActions negatif = scenario.envoyer(put(PRISES + prise + "/lignes/" + scenario.farine), "{\"quantite\": -1, \"uniteId\": \""
                + scenario.kg + "\"}");

        // Assert
        negatif.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].code").value("inventaire.quantite.invalide"));
    }

    @Test
    void doitRefuserLeComptageDUneDenreeInconnue() throws Exception {
        // Arrange
        String prise = ScenarioInventaire.idCree(commencer());

        // Act
        ResultActions inconnue = scenario.envoyer(put(PRISES + prise + "/lignes/" + UUID.randomUUID()), "{\"quantite\": 1, \"uniteId\": \""
                + scenario.kg + "\"}");

        // Assert
        inconnue.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].code").value("inventaire.denree.inconnue"));
    }

    @Test
    void doitRendre404PourUnePriseInconnue() throws Exception {
        // Act
        ResultActions inconnue = scenario.envoyer(get(PRISES + UUID.randomUUID()));

        // Assert
        inconnue.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("inventaire.prise.introuvable"));
    }

    @Test
    void doitRendre404PourTerminerUnePriseHorsPortee() throws Exception {
        // Arrange
        String prise = ScenarioInventaire.idCree(commencer());
        String limite = porteurHorsPortee();

        // Act
        ResultActions horsPortee = scenario.envoyer(post(PRISES + prise + "/terminer"), limite, "{}");

        // Assert
        horsPortee.andExpect(status().isNotFound());
    }

    @Test
    void doitRendre404PourLesLignesDUnePriseHorsPortee() throws Exception {
        // Arrange
        String prise = ScenarioInventaire.idCree(commencer());
        String limite = porteurHorsPortee();

        // Act
        ResultActions lignesHorsPortee = mvc.perform(get(PRISES + prise + "/lignes").header(HttpHeaders.AUTHORIZATION, limite));

        // Assert
        lignesHorsPortee.andExpect(status().isNotFound());
    }

    private String porteurHorsPortee() {
        return Jetons.porteurLimite(scenario.locataire, UUID.randomUUID(), "inventaire.lire", "inventaire.ecrire");
    }

    @Test
    void doitMontrerLeTheoriqueHorsComptageAveugleEtNeRienAjusterSansEcart() throws Exception {
        // Arrange
        scenario.envoyer(put(ScenarioInventaire.INVENTAIRE + "/parametres").header(HttpHeaders.IF_MATCH, "\"0\""),
                "{\"seuilEcart\": 10, \"comptageAveugle\": false}").andExpect(status().isNoContent());
        String prise = ScenarioInventaire.idCree(commencer());
        scenario.envoyer(get(PRISES + prise + "/lignes")).andExpect(jsonPath("$.elements[0].theorique").value(25.0));
        scenario.envoyer(put(PRISES + prise + "/lignes/" + scenario.farine), "{\"quantite\": 25, \"uniteId\": \"" + scenario.kg
                + "\"}").andExpect(status().isOk()).andExpect(jsonPath("$.ecart").value(0.0));

        // Act
        ResultActions terminee = scenario.envoyer(post(PRISES + prise + "/terminer"));

        // Assert
        terminee.andExpect(status().isOk()).andExpect(jsonPath("$.comptees").value(1));
        scenario.envoyer(get(site + "/mouvements")).andExpect(jsonPath("$.total").value(1));
        scenario.envoyer(get(PRISES + prise + "/lignes")).andExpect(jsonPath("$.elements[0].theorique").value(25.0))
                .andExpect(jsonPath("$.elements[0].quantite").value(25.0));
    }

    @Test
    void doitAjusterSelonLEcartDuCompteMemeSiUneLivraisonArriveAvantLaTerminaison() throws Exception {
        // Arrange
        String prise = ScenarioInventaire.idCree(commencer());
        scenario.envoyer(put(PRISES + prise + "/lignes/" + scenario.farine), "{\"quantite\": 24, \"uniteId\": \"" + scenario.kg
                + "\"}").andExpect(status().isOk()).andExpect(jsonPath("$.quantite").value(24.0));
        scenario.entree(scenario.farine, "10", "1.80", horloge.maintenant());

        // Act
        ResultActions terminee = scenario.envoyer(post(PRISES + prise + "/terminer"));

        // Assert
        terminee.andExpect(status().isOk());
        scenario.envoyer(get(site + "/mouvements")).andExpect(jsonPath("$.elements[0].nature").value("AJUSTEMENT"))
                .andExpect(jsonPath("$.elements[0].quantite").value(-1.0));
        scenario.envoyer(get(site + "/denrees")).andExpect(jsonPath("$.elements[0].theorique").value(34.0));
        scenario.envoyer(get(PRISES + prise + "/lignes")).andExpect(jsonPath("$.elements[0].theorique").value(25.0))
                .andExpect(jsonPath("$.elements[0].ecart").value(-1.0));
    }

    private ResultActions commencer() throws Exception {
        return scenario.envoyer(post(site + "/prises"), "{\"periodiciteId\": \"" + scenario.hebdomadaire + "\"}");
    }
}
