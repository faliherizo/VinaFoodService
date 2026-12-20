package ca.vinaitsolution.vinafoodservice.inventaire.api;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire.EnregistrerMouvementGestionnaire;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Lots, péremption, premier périmé premier sorti et délai d'échéance de bout en bout sur PostgreSQL (VF-12, EF-34). */
class LotsInventaireControllerTest extends IntegrationPostgres {

    @Autowired
    private EnregistrerMouvementGestionnaire entrees;
    @Autowired
    private Horloge horloge;
    private ScenarioLots scenario;
    private ScenarioInventaire inventaire;
    private String lots;
    private LocalDate aujourdhui;
    private Instant le;

    @BeforeEach
    void monterLeTenant() throws Exception {
        le = horloge.maintenant().minus(1, ChronoUnit.HOURS);
        aujourdhui = horloge.aujourdhui();
        scenario = new ScenarioLots(mvc, entrees).monter(le);
        inventaire = scenario.inventaire;
        lots = ScenarioInventaire.INVENTAIRE + "/sites/" + inventaire.site + "/lots";
    }

    @Test
    void doitCreerUnLotAuPointDEntreeEtLeMontrerAvecSonEcheance() throws Exception {
        // Act
        Optional<?> mouvement = scenario.entreeEnLot("10", aujourdhui.plusDays(2), Optional.of(scenario.congelateur), le);

        // Assert
        assertThat(mouvement).isPresent();
        inventaire.envoyer(get(lots)).andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elements[0].quantiteRestante").value(10.0))
                .andExpect(jsonPath("$.elements[0].numero").value("L-" + aujourdhui.plusDays(2)))
                .andExpect(jsonPath("$.elements[0].peremption").value(aujourdhui.plusDays(2).toString()))
                .andExpect(jsonPath("$.elements[0].nom").value("Farine tout usage"))
                .andExpect(jsonPath("$.elements[0].code").value("EPI-0003"))
                .andExpect(jsonPath("$.elements[0].uniteId").value(inventaire.kg))
                .andExpect(jsonPath("$.elements[0].lieu.nom").value("Congélateur 1"))
                .andExpect(jsonPath("$.elements[0].echeance").value("PROCHE"));
    }

    @Test
    void doitMarquerDepasseUnLotPerime() throws Exception {
        // Arrange
        scenario.entreeEnLot("3", aujourdhui.minusDays(1), Optional.empty(), le);

        // Act
        ResultActions reponse = inventaire.envoyer(get(lots));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.elements[0].echeance").value("DEPASSEE"))
                .andExpect(jsonPath("$.elements[0].lieu").doesNotExist());
    }

    @Test
    void doitConsommerLePremierPerimeParUnAjustement() throws Exception {
        // Arrange
        scenario.entreeEnLot("5", aujourdhui.plusDays(10), Optional.empty(), le);
        scenario.entreeEnLot("5", aujourdhui.plusDays(2), Optional.empty(), le);

        // Act
        ResultActions ajustement = inventaire.envoyer(post(ScenarioInventaire.INVENTAIRE + "/sites/" + inventaire.site + "/ajustements"),
                "{\"denreeId\": \"" + inventaire.farine + "\", \"quantite\": -6, \"uniteId\": \"" + inventaire.kg + "\", \"motifId\": \""
                        + inventaire.bris + "\"}");

        // Assert
        ajustement.andExpect(status().isCreated());
        inventaire.envoyer(get(lots)).andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elements[0].peremption").value(aujourdhui.plusDays(10).toString()))
                .andExpect(jsonPath("$.elements[0].quantiteRestante").value(4.0))
                .andExpect(jsonPath("$.elements[0].echeance").doesNotExist());
    }

    @Test
    void doitFiltrerLesLotsAEcheanceEtParDenree() throws Exception {
        // Arrange
        scenario.entreeEnLot("1", aujourdhui.plusDays(2), Optional.empty(), le);
        scenario.entreeEnLot("1", aujourdhui.plusDays(30), Optional.empty(), le);

        // Act
        ResultActions aEcheance = inventaire.envoyer(get(lots).param("aEcheance", "true"));

        // Assert
        aEcheance.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elements[0].peremption").value(aujourdhui.plusDays(2).toString()));
        inventaire.envoyer(get(lots).param("denreeId", inventaire.farine).param("taille", "1")).andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.elements.length()").value(1));
        inventaire.envoyer(get(lots).param("denreeId", UUID.randomUUID().toString())).andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void doitRetrouverUnLotParSonNumeroSansEgardALaCasse() throws Exception {
        // Arrange
        scenario.entreeEnLot("1", aujourdhui.plusDays(2), Optional.empty(), le);
        scenario.entreeEnLot("1", aujourdhui.plusDays(400), Optional.empty(), le);
        String recherche = ("l-" + aujourdhui.plusDays(400)).substring(0, 6);

        // Act
        ResultActions rappel = inventaire.envoyer(get(lots).param("numero", "  " + recherche + " "));

        // Assert
        rappel.andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elements[0].numero").value("L-" + aujourdhui.plusDays(400)));
        inventaire.envoyer(get(lots).param("numero", "Z-0")).andExpect(jsonPath("$.total").value(0));
        inventaire.envoyer(get(lots).param("numero", " ")).andExpect(jsonPath("$.total").value(2));
        inventaire.envoyer(get(lots).param("numero", "L".repeat(41))).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].champ").value("numero"))
                .andExpect(jsonPath("$.erreurs[0].code").value("inventaire.lot.numero-trop-long"));
    }

    @Test
    void doitElargirLEcheanceAuDelaiDuTenant() throws Exception {
        // Arrange
        scenario.entreeEnLot("1", aujourdhui.plusDays(10), Optional.empty(), le);

        // Act
        ResultActions remplace = inventaire.envoyer(put(ScenarioInventaire.INVENTAIRE + "/parametres").header(HttpHeaders.IF_MATCH, "\"0\""),
                "{\"seuilEcart\": 10, \"comptageAveugle\": true, \"delaiEcheanceJours\": 14}");

        // Assert
        remplace.andExpect(status().isNoContent());
        inventaire.envoyer(get(ScenarioInventaire.INVENTAIRE + "/parametres")).andExpect(jsonPath("$.delaiEcheanceJours").value(14));
        inventaire.envoyer(get(lots).param("aEcheance", "true")).andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elements[0].echeance").value("PROCHE"));
    }

    @Test
    void doitGarderLeDelaiDuTenantQuandLaDemandeNeLeNommePas() throws Exception {
        // Arrange
        String parametres = ScenarioInventaire.INVENTAIRE + "/parametres";
        inventaire.envoyer(put(parametres).header(HttpHeaders.IF_MATCH, "\"0\""),
                "{\"seuilEcart\": 10, \"comptageAveugle\": true, \"delaiEcheanceJours\": 14}").andExpect(status().isNoContent());

        // Act
        ResultActions sansDelai = inventaire.envoyer(put(parametres).header(HttpHeaders.IF_MATCH, "\"1\""),
                "{\"seuilEcart\": 20, \"comptageAveugle\": false}");

        // Assert
        sansDelai.andExpect(status().isNoContent());
        inventaire.envoyer(get(parametres)).andExpect(jsonPath("$.delaiEcheanceJours").value(14)).andExpect(jsonPath("$.seuilEcart").value(20));
    }

    @Test
    void doitRefuserUnDelaiDEcheanceHorsBornes() throws Exception {
        // Act
        ResultActions reponse = inventaire.envoyer(put(ScenarioInventaire.INVENTAIRE + "/parametres").header(HttpHeaders.IF_MATCH, "\"0\""),
                "{\"seuilEcart\": 10, \"comptageAveugle\": true, \"delaiEcheanceJours\": 91}");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("delaiEcheanceJours"))
                .andExpect(jsonPath("$.erreurs[0].code").value("inventaire.delai-echeance.invalide"));
    }

    @Test
    void doitInscrireEnLotLeStockHorsLotSansLeDepasser() throws Exception {
        // Act
        ResultActions inscription = inventaire.envoyer(post(lots), corpsLot("20", aujourdhui.plusDays(5)));

        // Assert
        inscription.andExpect(status().isCreated()).andExpect(jsonPath("$.id").isNotEmpty());
        inventaire.envoyer(post(lots), corpsLot("6", aujourdhui.plusDays(5))).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].champ").value("quantite"))
                .andExpect(jsonPath("$.erreurs[0].code").value("inventaire.lot.quantite-hors-lot-insuffisante"));
        inventaire.envoyer(get(ScenarioInventaire.INVENTAIRE + "/sites/" + inventaire.site + "/mouvements"))
                .andExpect(jsonPath("$.total").value(1));
    }

    @Test
    void doitRefuserUneInscriptionIncompleteChampParChamp() throws Exception {
        // Act
        ResultActions reponse = inventaire.envoyer(post(lots), "{\"numero\": \"" + "N".repeat(41) + "\", \"lieuId\": \""
                + UUID.randomUUID() + "\"}");

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[*].champ").value(hasItem("denreeId")))
                .andExpect(jsonPath("$.erreurs[*].code").value(hasItem("inventaire.quantite.invalide")))
                .andExpect(jsonPath("$.erreurs[*].code").value(hasItem("inventaire.lot.peremption-requise")))
                .andExpect(jsonPath("$.erreurs[*].code").value(hasItem("inventaire.lot.numero-trop-long")))
                .andExpect(jsonPath("$.erreurs[*].code").value(hasItem("inventaire.lieu.inconnu")));
    }

    @Test
    void doitRefuserAuPointDEntreeUnLotRangeDansUnLieuInconnu() {
        // Arrange
        Optional<String> inconnu = Optional.of(UUID.randomUUID().toString());
        LocalDate peremption = aujourdhui.plusDays(5);

        // Act
        ValidationEchouee erreur = catchThrowableOfType(ValidationEchouee.class, () -> scenario.entreeEnLot("1", peremption, inconnu, le));

        // Assert
        assertThat(erreur.erreurs()).extracting(ErreurChamp::champ).containsExactly("lieuId");
    }

    @Test
    void doitRendre404HorsPorteeEt403SansLaPermissionDEcrire() throws Exception {
        // Arrange
        String limite = Jetons.porteurLimite(inventaire.locataire, UUID.randomUUID(), "inventaire.lire", "inventaire.ecrire");
        String lecteur = Jetons.porteur(inventaire.locataire, "inventaire.lire");

        // Act
        ResultActions horsPortee = mvc.perform(get(lots).header(HttpHeaders.AUTHORIZATION, limite));

        // Assert
        horsPortee.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("inventaire.site.introuvable"));
        inventaire.envoyer(post(lots), limite, corpsLot("1", aujourdhui)).andExpect(status().isNotFound());
        inventaire.envoyer(post(lots), lecteur, corpsLot("1", aujourdhui)).andExpect(status().isForbidden());
    }

    private String corpsLot(String quantite, LocalDate peremption) {
        return "{\"denreeId\": \"" + inventaire.farine + "\", \"quantite\": " + quantite + ", \"uniteId\": \"" + inventaire.kg
                + "\", \"peremption\": \"" + peremption + "\", \"numero\": \"L-77\", \"lieuId\": \"" + scenario.congelateur + "\"}";
    }
}
