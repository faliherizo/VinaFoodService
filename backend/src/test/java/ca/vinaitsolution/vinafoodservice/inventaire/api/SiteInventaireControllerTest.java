package ca.vinaitsolution.vinafoodservice.inventaire.api;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire.EnregistrerMouvementGestionnaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.OrigineMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.TypeOrigine;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Inventaire théorique, valeur, journal, ajustement motivé, bilan et paramètres de bout en bout sur PostgreSQL (VF-11). */
class SiteInventaireControllerTest extends IntegrationPostgres {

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
    void doitMontrerLaValeurEtLaSyntheseDuSite() throws Exception {
        // Act
        ResultActions synthese = scenario.envoyer(get(site));
        ResultActions valeurs = scenario.envoyer(get(ScenarioInventaire.INVENTAIRE + "/valeurs"));

        // Assert
        synthese.andExpect(status().isOk()).andExpect(jsonPath("$.valeur").value(45.0)).andExpect(jsonPath("$.nombreDenrees").value(1))
                .andExpect(jsonPath("$.nombreNegatifs").value(0)).andExpect(jsonPath("$.seuilEcart").value(10))
                .andExpect(jsonPath("$.priseEnCours").doesNotExist());
        valeurs.andExpect(status().isOk()).andExpect(jsonPath("$[0].siteId").value(scenario.site))
                .andExpect(jsonPath("$[0].code").value("CAMP")).andExpect(jsonPath("$[0].valeur").value(45.0));
    }

    @Test
    void doitMontrerLInventaireTheoriqueParDenree() throws Exception {
        // Act
        ResultActions reponse = scenario.envoyer(get(site + "/denrees"));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elements[0].nom").value("Farine tout usage"))
                .andExpect(jsonPath("$.elements[0].theorique").value(25.0))
                .andExpect(jsonPath("$.elements[0].valeur").value(45.0))
                .andExpect(jsonPath("$.elements[0].coutUnitaire").value(1.8));
    }

    @Test
    void doitAjusterParUnMouvementMotiveDansLUniteSaisie() throws Exception {
        // Act
        ResultActions ajustement = scenario.envoyer(post(site + "/ajustements"), "{\"denreeId\": \"" + scenario.farine
                + "\", \"quantite\": -0.1, \"uniteId\": \"" + scenario.sac + "\", \"motifId\": \"" + scenario.bris
                + "\", \"commentaire\": \"Sac percé\"}");

        // Assert
        ajustement.andExpect(status().isCreated());
        scenario.envoyer(get(site + "/mouvements")).andExpect(status().isOk()).andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.elements[0].nature").value("AJUSTEMENT"))
                .andExpect(jsonPath("$.elements[0].quantite").value(-2.0))
                .andExpect(jsonPath("$.elements[0].valeur").value(-3.6))
                .andExpect(jsonPath("$.elements[0].commentaire").value("Sac percé"))
                .andExpect(jsonPath("$.elements[0].nomDenree").value("Farine tout usage"))
                .andExpect(jsonPath("$.elements[1].nature").value("ENTREE"))
                .andExpect(jsonPath("$.elements[1].origine.type").value("RECEPTION"));
        scenario.envoyer(get(site + "/denrees")).andExpect(jsonPath("$.elements[0].theorique").value(23.0));
    }

    @Test
    void doitRefuserUnAjustementIncompletChampParChamp() throws Exception {
        // Act
        ResultActions reponse = scenario.envoyer(post(site + "/ajustements"), "{\"commentaire\": \"" + "x".repeat(501) + "\"}");

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[*].champ").value(hasItem("denreeId")))
                .andExpect(jsonPath("$.erreurs[*].code").value(hasItem("inventaire.quantite.invalide")))
                .andExpect(jsonPath("$.erreurs[*].code").value(hasItem("inventaire.motif.inconnu")))
                .andExpect(jsonPath("$.erreurs[*].code").value(hasItem("inventaire.commentaire.trop-long")));
    }

    @Test
    void doitRefuserUneUniteInconvertible() throws Exception {
        // Act
        ResultActions reponse = scenario.envoyer(post(site + "/ajustements"), "{\"denreeId\": \"" + scenario.farine
                + "\", \"quantite\": 1, \"uniteId\": \"" + UUID.randomUUID() + "\", \"motifId\": \"" + scenario.bris + "\"}");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("uniteId"))
                .andExpect(jsonPath("$.erreurs[0].code").value("inventaire.unite.inconvertible"));
    }

    @Test
    void doitFiltrerLeJournalParDenreeEtParJour() throws Exception {
        // Act
        ResultActions autreDenree = scenario.envoyer(get(site + "/mouvements?denreeId=" + UUID.randomUUID()));
        ResultActions periodePassee = scenario.envoyer(get(site + "/mouvements?du=2020-01-01&au=2020-01-31"));

        // Assert
        autreDenree.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(0));
        periodePassee.andExpect(status().isOk()).andExpect(jsonPath("$.elements", hasSize(0)));
    }

    @Test
    void doitFaireLeBilanDesEntreesUtilisationsEtCorrections() throws Exception {
        // Arrange
        scenario.envoyer(post(site + "/ajustements"), "{\"denreeId\": \"" + scenario.farine + "\", \"quantite\": -1, \"uniteId\": \""
                + scenario.kg + "\", \"motifId\": \"" + scenario.bris + "\"}").andExpect(status().isCreated());

        // Act
        ResultActions reponse = scenario.envoyer(get(site + "/bilan"));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.elements[0].entrees.quantite").value(25.0))
                .andExpect(jsonPath("$.elements[0].entrees.valeur").value(45.0))
                .andExpect(jsonPath("$.elements[0].corrections.quantite").value(-1.0))
                .andExpect(jsonPath("$.elements[0].utilisations.quantite").value(0.0));
    }

    @Test
    void doitRefuserUnePeriodeInversee() throws Exception {
        // Act
        ResultActions reponse = scenario.envoyer(get(site + "/bilan?du=2026-12-10&au=2026-12-01"));

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].code").value("inventaire.periode.invalide"));
    }

    @Test
    void doitIgnorerUneOrigineDejaEnregistree() {
        // Arrange
        OrigineMouvement reception = new OrigineMouvement(TypeOrigine.RECEPTION, UUID.randomUUID());
        Instant le = horloge.maintenant();
        ScenarioInventaire.Livraison livraison = new ScenarioInventaire.Livraison(reception, scenario.farine, "5", "2");

        // Act
        boolean premier = scenario.entree(livraison, le).isPresent();
        boolean second = scenario.entree(livraison, le).isPresent();

        // Assert
        assertThat(premier).isTrue();
        assertThat(second).isFalse();
    }

    @Test
    void doitRendre404HorsPorteeOuDansUnAutreTenant() throws Exception {
        // Arrange
        String limite = Jetons.porteurLimite(scenario.locataire, UUID.randomUUID(), "inventaire.lire", "inventaire.ecrire");
        String autreTenant = Jetons.porteur(UUID.randomUUID(), "inventaire.lire");

        // Act
        ResultActions horsPortee = mvc.perform(get(site).header(HttpHeaders.AUTHORIZATION, limite));
        ResultActions ailleurs = mvc.perform(get(site + "/denrees").header(HttpHeaders.AUTHORIZATION, autreTenant));
        ResultActions inexistant = scenario.envoyer(get(ScenarioInventaire.INVENTAIRE + "/sites/" + UUID.randomUUID()));

        // Assert
        horsPortee.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("inventaire.site.introuvable"));
        ailleurs.andExpect(status().isNotFound());
        inexistant.andExpect(status().isNotFound());
    }

    @Test
    void doitRefuserSansLaPermission() throws Exception {
        // Arrange
        String lecteur = Jetons.porteur(scenario.locataire, "inventaire.lire");

        // Act
        ResultActions ecriture = scenario.envoyer(post(site + "/ajustements"), lecteur, "{}");
        ResultActions lecture = mvc.perform(get(site).header(HttpHeaders.AUTHORIZATION, Jetons.porteur(scenario.locataire, "menu.lire")));

        // Assert
        ecriture.andExpect(status().isForbidden());
        lecture.andExpect(status().isForbidden());
    }

    @Test
    void doitListerLesReferencesDesignees() throws Exception {
        // Act
        ResultActions reponse = scenario.envoyer(get(ScenarioInventaire.INVENTAIRE + "/references"));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.motifs[0].code").value("BRIS"))
                .andExpect(jsonPath("$.periodicites[0].code").value("HEBDOMADAIRE"))
                .andExpect(jsonPath("$.unites", hasSize(2)));
    }

    @Test
    void doitRemplacerLesParametresALaVersionLue() throws Exception {
        // Arrange
        String parametres = ScenarioInventaire.INVENTAIRE + "/parametres";
        scenario.envoyer(get(parametres)).andExpect(status().isOk()).andExpect(header().string(HttpHeaders.ETAG, "\"0\""))
                .andExpect(jsonPath("$.comptageAveugle").value(true));

        // Act
        ResultActions sansVersion = scenario.envoyer(put(parametres), "{\"seuilEcart\": 15, \"comptageAveugle\": false}");
        ResultActions remplace = scenario.envoyer(put(parametres).header(HttpHeaders.IF_MATCH, "\"0\""),
                "{\"seuilEcart\": 15, \"comptageAveugle\": false}");
        ResultActions perime = scenario.envoyer(put(parametres).header(HttpHeaders.IF_MATCH, "\"0\""),
                "{\"seuilEcart\": 20, \"comptageAveugle\": true}");
        ResultActions invalide = scenario.envoyer(put(parametres).header(HttpHeaders.IF_MATCH, "\"1\""), "{\"seuilEcart\": 0}");

        // Assert
        sansVersion.andExpect(status().isPreconditionRequired());
        remplace.andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, startsWith("\"1")));
        perime.andExpect(status().isConflict());
        invalide.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[*].champ").value(hasItem("seuilEcart")))
                .andExpect(jsonPath("$.erreurs[*].champ").value(hasItem("comptageAveugle")));
        scenario.envoyer(get(parametres)).andExpect(jsonPath("$.seuilEcart").value(15)).andExpect(jsonPath("$.version").value(1));
    }

    @Test
    void doitReserverLesParametresALAdministrationDuTenant() throws Exception {
        // Arrange
        String limite = Jetons.porteurLimite(scenario.locataire, UUID.fromString(scenario.site), "inventaire.configurer");

        // Act
        ResultActions reponse = scenario.envoyer(put(ScenarioInventaire.INVENTAIRE + "/parametres").header(HttpHeaders.IF_MATCH, "\"0\""),
                limite, "{\"seuilEcart\": 15, \"comptageAveugle\": false}");

        // Assert
        reponse.andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("inventaire.parametres.hors-portee"));
    }
}
