package ca.vinaitsolution.vinafoodservice.inventaire.api;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire.EnregistrerMouvementGestionnaire;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import com.jayway.jsonpath.JsonPath;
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

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Registre de congélation : denrées et surplus congelés, date limite calculée, retraits, de bout en bout sur PostgreSQL (VF-12, EF-44). */
class CongelationsControllerTest extends IntegrationPostgres {

    @Autowired
    private EnregistrerMouvementGestionnaire entrees;
    @Autowired
    private Horloge horloge;
    private ScenarioLots scenario;
    private ScenarioInventaire inventaire;
    private String site;
    private String congelations;
    private LocalDate aujourdhui;
    private Instant le;

    @BeforeEach
    void monterLeTenant() throws Exception {
        le = horloge.maintenant().minus(1, ChronoUnit.HOURS);
        aujourdhui = horloge.aujourdhui();
        scenario = new ScenarioLots(mvc, entrees).monter(le);
        inventaire = scenario.inventaire;
        site = ScenarioInventaire.INVENTAIRE + "/sites/" + inventaire.site;
        congelations = site + "/congelations";
    }

    @Test
    void doitProposerLesLieuxLesDureesLisiblesEtLesSurplusCongelables() throws Exception {
        // Arrange
        String surplus = scenario.surplus(proprietaire(), "12", aujourdhui, aujourdhui.plusDays(2));
        scenario.surplus(proprietaire(), "5", aujourdhui.minusDays(5), aujourdhui.minusDays(1));

        // Act
        ResultActions reponse = inventaire.envoyer(get(site + "/references-congelation"));

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$.lieux[0].id").value(scenario.congelateur))
                .andExpect(jsonPath("$.lieux[0].nom").value("Congélateur 1"))
                .andExpect(jsonPath("$.durees", hasSize(2)))
                .andExpect(jsonPath("$.durees[*].code").value(hasItem("P3M")))
                .andExpect(jsonPath("$.surplus", hasSize(1)))
                .andExpect(jsonPath("$.surplus[0].id").value(surplus))
                .andExpect(jsonPath("$.surplus[0].nomMets").value("Pâté chinois"))
                .andExpect(jsonPath("$.surplus[0].portionsCongelables").value(12.0));
    }

    @Test
    void doitCongelerUneDenreeDUnLotEnUnLotEnfantACalculerLaDateLimite() throws Exception {
        // Arrange
        scenario.entreeEnLot("10", aujourdhui.plusDays(3), Optional.empty(), le);
        String lot = JsonPath.read(inventaire.envoyer(get(site + "/lots")).andReturn().getResponse().getContentAsString(),
                "$.elements[0].id");

        // Act
        ResultActions congelation = inventaire.envoyer(post(congelations), "{\"denreeId\": \"" + inventaire.farine + "\", \"lotId\": \""
                + lot + "\", \"quantite\": 4, \"uniteId\": \"" + inventaire.kg + "\", \"dureeId\": \"" + scenario.troisMois
                + "\", \"lieuId\": \"" + scenario.congelateur + "\", \"precision\": \" Tablette 3 \"}");

        // Assert
        congelation.andExpect(status().isCreated());
        inventaire.envoyer(get(congelations)).andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elements[0].produit.type").value("DENREE"))
                .andExpect(jsonPath("$.elements[0].produit.nom").value("Farine tout usage"))
                .andExpect(jsonPath("$.elements[0].produit.numeroLot").value("L-" + aujourdhui.plusDays(3)))
                .andExpect(jsonPath("$.elements[0].quantite").value(4.0))
                .andExpect(jsonPath("$.elements[0].restante").value(4.0))
                .andExpect(jsonPath("$.elements[0].uniteId").value(inventaire.kg))
                .andExpect(jsonPath("$.elements[0].congeleLe").value(aujourdhui.toString()))
                .andExpect(jsonPath("$.elements[0].duree.code").value("P3M"))
                .andExpect(jsonPath("$.elements[0].emplacement.nomLieu").value("Congélateur 1"))
                .andExpect(jsonPath("$.elements[0].emplacement.precision").value("Tablette 3"))
                .andExpect(jsonPath("$.elements[0].utiliserAuPlusTard").value(aujourdhui.plusMonths(3).toString()))
                .andExpect(jsonPath("$.elements[0].echeance").doesNotExist())
                .andExpect(jsonPath("$.elements[0].auteur").isNotEmpty());
        inventaire.envoyer(get(site + "/lots")).andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.elements[0].quantiteRestante").value(6.0))
                .andExpect(jsonPath("$.elements[1].congeleLe").value(aujourdhui.toString()))
                .andExpect(jsonPath("$.elements[1].quantiteRestante").value(4.0));
    }

    @Test
    void doitCongelerDuStockHorsLotSansDepasserCeQuiEstDisponible() throws Exception {
        // Act
        ResultActions congelation = inventaire.envoyer(post(congelations), corpsDenree("5"));

        // Assert
        congelation.andExpect(status().isCreated());
        inventaire.envoyer(get(site + "/lots")).andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elements[0].numero").doesNotExist())
                .andExpect(jsonPath("$.elements[0].quantiteRestante").value(5.0));
        inventaire.envoyer(post(congelations), corpsDenree("21")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].code").value("inventaire.congelation.quantite-depassee"));
    }

    @Test
    void doitCongelerUnSurplusPuisEnRetirerDesPortions() throws Exception {
        // Arrange
        String surplus = scenario.surplus(proprietaire(), "12", aujourdhui, aujourdhui.plusDays(2));
        String congelation = ScenarioInventaire.idCree(inventaire.envoyer(post(congelations), corpsSurplus(surplus, "8")));

        // Act
        ResultActions retrait = inventaire.envoyer(post(retraits(congelation)), "{\"quantite\": 3}");

        // Assert
        retrait.andExpect(status().isNoContent());
        inventaire.envoyer(get(congelations)).andExpect(jsonPath("$.elements[0].produit.type").value("SURPLUS"))
                .andExpect(jsonPath("$.elements[0].produit.surplusId").value(surplus))
                .andExpect(jsonPath("$.elements[0].restante").value(5.0))
                .andExpect(jsonPath("$.elements[0].uniteId").doesNotExist());
        inventaire.envoyer(get(site + "/references-congelation")).andExpect(jsonPath("$.surplus[0].portionsCongelables").value(4.0));
        inventaire.envoyer(post(congelations), corpsSurplus(surplus, "5")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].code").value("inventaire.congelation.quantite-depassee"));
    }

    @Test
    void doitSortirDuRegistreCourantUnSurplusEntierementRetire() throws Exception {
        // Arrange
        String surplus = scenario.surplus(proprietaire(), "12", aujourdhui, aujourdhui.plusDays(2));
        String congelation = ScenarioInventaire.idCree(inventaire.envoyer(post(congelations), corpsSurplus(surplus, "12")));
        inventaire.envoyer(post(retraits(congelation)), "{\"quantite\": 13}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].code").value("inventaire.congelation.quantite-depassee"));

        // Act
        ResultActions retrait = inventaire.envoyer(post(retraits(congelation)), "{\"quantite\": 12}");

        // Assert
        retrait.andExpect(status().isNoContent());
        inventaire.envoyer(get(congelations)).andExpect(jsonPath("$.total").value(0));
        inventaire.envoyer(get(congelations).param("tout", "true")).andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elements[0].restante").value(0.0));
        inventaire.envoyer(get(site + "/references-congelation")).andExpect(jsonPath("$.surplus", hasSize(0)));
    }

    @Test
    void doitRenvoyerLeRetraitDUneDenreeAuxMouvementsDeLInventaire() throws Exception {
        // Arrange
        String congelation = ScenarioInventaire.idCree(inventaire.envoyer(post(congelations), corpsDenree("2")));

        // Act
        ResultActions retrait = inventaire.envoyer(post(retraits(congelation)), "{\"quantite\": 1}");

        // Assert
        retrait.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("inventaire.congelation.retrait-par-inventaire"));
    }

    @Test
    void doitRefuserUnRetraitSansQuantiteOuInconnu() throws Exception {
        // Arrange
        String surplus = scenario.surplus(proprietaire(), "12", aujourdhui, aujourdhui.plusDays(2));
        String congelation = ScenarioInventaire.idCree(inventaire.envoyer(post(congelations), corpsSurplus(surplus, "4")));

        // Act
        ResultActions sansQuantite = inventaire.envoyer(post(retraits(congelation)), "{}");

        // Assert
        sansQuantite.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("quantite"));
        inventaire.envoyer(post(retraits(UUID.randomUUID().toString())), "{\"quantite\": 1}").andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("inventaire.congelation.introuvable"));
        String autreTenant = Jetons.porteur(UUID.randomUUID(), "inventaire.ecrire");
        inventaire.envoyer(post(retraits(congelation)), autreTenant, "{\"quantite\": 1}").andExpect(status().isNotFound());
        String horsPortee = Jetons.porteurLimite(inventaire.locataire, UUID.randomUUID(), "inventaire.ecrire");
        inventaire.envoyer(post(retraits(congelation)), horsPortee, "{\"quantite\": 1}").andExpect(status().isNotFound());
    }

    @Test
    void doitRefuserUneCongelationIncompleteChampParChamp() throws Exception {
        // Act
        ResultActions reponse = inventaire.envoyer(post(congelations), "{\"congeleLe\": \"" + aujourdhui.plusDays(1) + "\", \"dureeId\": \""
                + scenario.illisible + "\", \"precision\": \"" + "P".repeat(61) + "\"}");

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[*].code").value(hasItem("inventaire.congelation.produit-requis")))
                .andExpect(jsonPath("$.erreurs[*].code").value(hasItem("inventaire.congelation.date-hors-bornes")))
                .andExpect(jsonPath("$.erreurs[*].code").value(hasItem("inventaire.duree.inconnue")))
                .andExpect(jsonPath("$.erreurs[*].code").value(hasItem("inventaire.lieu.inconnu")))
                .andExpect(jsonPath("$.erreurs[*].code").value(hasItem("inventaire.emplacement.trop-long")));
    }

    @Test
    void doitRefuserUnSurplusInconnuPerimeOuSansPortions() throws Exception {
        // Arrange
        String perime = scenario.surplus(proprietaire(), "5", aujourdhui.minusDays(5), aujourdhui.minusDays(1));

        // Act
        ResultActions reponse = inventaire.envoyer(post(congelations), corpsSurplus(perime, "2"));

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].code").value("inventaire.surplus.perime"));
        inventaire.envoyer(post(congelations), corpsSurplus(UUID.randomUUID().toString(), "2")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].code").value("inventaire.surplus.inconnu"));
        inventaire.envoyer(post(congelations), corpsSurplus(perime, "0")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[*].code").value(hasItem("inventaire.quantite.invalide")));
    }

    @Test
    void doitRefuserUnLotInconnuOuDejaCongele() throws Exception {
        // Arrange
        inventaire.envoyer(post(congelations), corpsDenree("2")).andExpect(status().isCreated());
        String congele = JsonPath.read(inventaire.envoyer(get(site + "/lots")).andReturn().getResponse().getContentAsString(),
                "$.elements[0].id");

        // Act
        ResultActions dejaCongele = inventaire.envoyer(post(congelations), corpsLot(congele));

        // Assert
        dejaCongele.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].code").value("inventaire.lot.deja-congele"));
        inventaire.envoyer(post(congelations), corpsLot(UUID.randomUUID().toString())).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].code").value("inventaire.lot.inconnu"));
    }

    @Test
    void doitRefuserUnJourTropAncienUneDureePasEncoreEnVigueurEtUnLotDUnAutreSite() throws Exception {
        // Arrange
        String aVenir = inventaire.valeur(scenario.durees, "P1M", aujourdhui.plusDays(30).toString());
        UUID ailleurs = UUID.randomUUID();
        proprietaire().sql("INSERT INTO inventaire.lot (locataire_id, id, site_id, denree_id, unite_id, numero, peremption, cree_par, "
                        + "cree_le) VALUES (:locataire, :id, :site, :denree, :unite, 'L-9', :peremption, 'chef-demo', now())")
                .param("locataire", inventaire.locataire).param("id", ailleurs).param("site", UUID.randomUUID())
                .param("denree", UUID.fromString(inventaire.farine)).param("unite", UUID.fromString(inventaire.kg))
                .param("peremption", aujourdhui).update();
        UUID autreDenree = UUID.randomUUID();
        proprietaire().sql("INSERT INTO inventaire.lot (locataire_id, id, site_id, denree_id, unite_id, numero, peremption, cree_par, "
                        + "cree_le) VALUES (:locataire, :id, :site, :denree, :unite, 'L-8', :peremption, 'chef-demo', now())")
                .param("locataire", inventaire.locataire).param("id", autreDenree).param("site", UUID.fromString(inventaire.site))
                .param("denree", UUID.randomUUID()).param("unite", UUID.fromString(inventaire.kg)).param("peremption", aujourdhui).update();

        // Act
        ResultActions reponse = inventaire.envoyer(post(congelations), "{\"denreeId\": \"" + inventaire.farine + "\", \"lotId\": \""
                + ailleurs + "\", \"quantite\": 1, \"uniteId\": \"" + inventaire.kg + "\", \"congeleLe\": \"" + aujourdhui.minusDays(8)
                + "\", \"dureeId\": \"" + aVenir + "\", \"lieuId\": \"" + scenario.congelateur + "\"}");

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[*].code").value(hasItem("inventaire.congelation.date-hors-bornes")))
                .andExpect(jsonPath("$.erreurs[*].code").value(hasItem("inventaire.duree.inconnue")))
                .andExpect(jsonPath("$.erreurs[*].code").value(hasItem("inventaire.lot.inconnu")));
        inventaire.envoyer(post(congelations), corpsLot(autreDenree.toString())).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].code").value("inventaire.lot.inconnu"));
    }

    @Test
    void doitRendre404HorsPorteeEt403SansLaPermissionDEcrire() throws Exception {
        // Arrange
        String limite = Jetons.porteurLimite(inventaire.locataire, UUID.randomUUID(), "inventaire.lire", "inventaire.ecrire");
        String lecteur = Jetons.porteur(inventaire.locataire, "inventaire.lire");

        // Act
        ResultActions horsPortee = mvc.perform(get(congelations).header(HttpHeaders.AUTHORIZATION, limite));

        // Assert
        horsPortee.andExpect(status().isNotFound());
        mvc.perform(get(site + "/references-congelation").header(HttpHeaders.AUTHORIZATION, limite)).andExpect(status().isNotFound());
        inventaire.envoyer(post(congelations), limite, corpsDenree("1")).andExpect(status().isNotFound());
        inventaire.envoyer(post(congelations), lecteur, corpsDenree("1")).andExpect(status().isForbidden());
        inventaire.envoyer(post(retraits(UUID.randomUUID().toString())), lecteur, "{\"quantite\": 1}").andExpect(status().isForbidden());
    }

    private static String retraits(String congelation) {
        return ScenarioInventaire.INVENTAIRE + "/congelations/" + congelation + "/retraits";
    }

    private String corpsDenree(String quantite) {
        return "{\"denreeId\": \"" + inventaire.farine + "\", \"quantite\": " + quantite + ", \"uniteId\": \"" + inventaire.kg
                + "\", \"congeleLe\": \"" + aujourdhui + "\", \"dureeId\": \"" + scenario.troisMois + "\", \"lieuId\": \""
                + scenario.congelateur + "\"}";
    }

    private String corpsLot(String lot) {
        return "{\"denreeId\": \"" + inventaire.farine + "\", \"lotId\": \"" + lot + "\", \"quantite\": 1, \"uniteId\": \"" + inventaire.kg
                + "\", \"dureeId\": \"" + scenario.troisMois + "\", \"lieuId\": \"" + scenario.congelateur + "\"}";
    }

    private String corpsSurplus(String surplus, String portions) {
        return "{\"surplusId\": \"" + surplus + "\", \"quantite\": " + portions + ", \"dureeId\": \"" + scenario.troisMois
                + "\", \"lieuId\": \"" + scenario.congelateur + "\"}";
    }
}
