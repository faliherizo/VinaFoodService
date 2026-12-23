package ca.vinaitsolution.vinafoodservice.inventaire.api;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire.EnregistrerMouvementGestionnaire;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Registre de congélation et lots tenus hors ligne sur la tablette, de bout en bout sur PostgreSQL réel (VF-40 ; EF-38, EF-58, ENF-15 ;
 * ADR 0168) : blocs des données du site selon les permissions, mise au congélateur, sortie en conflit si une autre personne a retiré
 * après la lecture, inscription d'un lot reçu.
 */
class InventaireHorsLigneTest extends IntegrationPostgres {

    private static final String LOTS_SYNCHRONISES = "/api/v1/synchronisation/lots";

    @Autowired
    private EnregistrerMouvementGestionnaire entrees;
    @Autowired
    private Horloge horloge;
    private ScenarioLots scenario;
    private ScenarioInventaire inventaire;
    private String tablette;
    private String paquet;
    private LocalDate aujourdhui;

    @BeforeEach
    void monterLeTenant() throws Exception {
        aujourdhui = horloge.aujourdhui();
        scenario = new ScenarioLots(mvc, entrees).monter(horloge.maintenant().minus(1, ChronoUnit.HOURS));
        inventaire = scenario.inventaire;
        tablette = Jetons.porteur(inventaire.locataire, "synchronisation.synchroniser", "inventaire.lire", "inventaire.ecrire");
        paquet = "/api/v1/synchronisation/sites/" + inventaire.site + "/paquet";
    }

    @Test
    void doitJoindreLesLieuxLeRegistreDeCongelationEtLesDenreesDuSite() throws Exception {
        // Arrange
        String surplus = scenario.surplus(proprietaire(), "12", aujourdhui, aujourdhui.plusDays(2));

        // Act
        ResultActions reponse = inventaire.envoyer(get(paquet), tablette, "");

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$.lieux[0].id").value(scenario.congelateur))
                .andExpect(jsonPath("$.congelation.durees", hasSize(2)))
                .andExpect(jsonPath("$.congelation.congelables[0].surplusId").value(surplus))
                .andExpect(jsonPath("$.congelation.congelables[0].portions").value(12.0))
                .andExpect(jsonPath("$.congelation.auCongelateur", hasSize(0)))
                .andExpect(jsonPath("$.denreesLot[0].denreeId").value(inventaire.farine))
                .andExpect(jsonPath("$.denreesLot[0].uniteId").value(inventaire.kg))
                .andExpect(jsonPath("$.production", nullValue()));
    }

    @Test
    void doitTaireLeRegistreDeCongelationAQuiNePeutPasLeLire() throws Exception {
        // Arrange
        String ecriture = Jetons.porteur(inventaire.locataire, "synchronisation.synchroniser", "inventaire.ecrire");

        // Act
        ResultActions reponse = inventaire.envoyer(get(paquet), ecriture, "");

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.congelation", nullValue()))
                .andExpect(jsonPath("$.denreesLot", hasSize(1))).andExpect(jsonPath("$.lieux", hasSize(1)));
    }

    @Test
    void doitMettreUnSurplusAuCongelateurPuisLeSortir() throws Exception {
        // Arrange
        String surplus = scenario.surplus(proprietaire(), "12", aujourdhui, aujourdhui.plusDays(2));

        // Act
        ResultActions congelation = synchroniser(tablette, "CONGELATION_SURPLUS", "congelation", "{\"siteId\": \"" + inventaire.site
                + "\", \"surplusId\": \"" + surplus + "\", \"portions\": 10, \"dureeId\": \"" + scenario.troisMois + "\", \"lieuId\": \""
                + scenario.congelateur + "\"}");

        // Assert
        congelation.andExpect(status().isOk()).andExpect(jsonPath("$.resultats[0].statut").value("APPLIQUEE"));
        String congele = JsonPath.read(inventaire.envoyer(get(paquet), tablette, "").andReturn().getResponse().getContentAsString(),
                "$.congelation.auCongelateur[0].congelationId");
        inventaire.envoyer(get(paquet), tablette, "").andExpect(jsonPath("$.congelation.auCongelateur[0].restantes").value(10.0))
                .andExpect(jsonPath("$.congelation.auCongelateur[0].nomLieu").value("Congélateur 1"));
        synchroniser(tablette, "SORTIE_CONGELATION", "sortie", sortie(congele, "4", Instant.now()))
                .andExpect(jsonPath("$.resultats[0].statut").value("APPLIQUEE"));
        inventaire.envoyer(get(paquet), tablette, "").andExpect(jsonPath("$.congelation.auCongelateur[0].restantes").value(6.0));
    }

    @Test
    void doitTaireALaTabletteUneDenreeAuCongelateur() throws Exception {
        // Arrange
        scenario.entreeEnLot("10", aujourdhui.plusDays(3), Optional.empty(), horloge.maintenant().minus(1, ChronoUnit.HOURS));
        String site = ScenarioInventaire.INVENTAIRE + "/sites/" + inventaire.site;
        String lot = JsonPath.read(inventaire.envoyer(get(site + "/lots")).andReturn().getResponse().getContentAsString(),
                "$.elements[0].id");
        inventaire.envoyer(post(site + "/congelations"), "{\"denreeId\": \"" + inventaire.farine + "\", \"lotId\": \"" + lot
                + "\", \"quantite\": 4, \"uniteId\": \"" + inventaire.kg + "\", \"dureeId\": \"" + scenario.troisMois
                + "\", \"lieuId\": \"" + scenario.congelateur + "\"}").andExpect(status().isCreated());

        // Act
        ResultActions reponse = inventaire.envoyer(get(paquet), tablette, "");

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.congelation.auCongelateur", hasSize(0)));
    }

    @Test
    void doitRendreEnConflitUneSortieQuandUneAutrePersonneARetireApresLaLecture() throws Exception {
        // Arrange
        String surplus = scenario.surplus(proprietaire(), "12", aujourdhui, aujourdhui.plusDays(2));
        synchroniser(tablette, "CONGELATION_SURPLUS", "congelation", "{\"siteId\": \"" + inventaire.site + "\", \"surplusId\": \""
                + surplus + "\", \"portions\": 10, \"dureeId\": \"" + scenario.troisMois + "\", \"lieuId\": \"" + scenario.congelateur + "\"}")
                .andExpect(jsonPath("$.resultats[0].statut").value("APPLIQUEE"));
        String congele = JsonPath.read(inventaire.envoyer(get(paquet), tablette, "").andReturn().getResponse().getContentAsString(),
                "$.congelation.auCongelateur[0].congelationId");
        Instant lu = Instant.now().minusSeconds(60);
        inventaire.envoyer(post(ScenarioInventaire.INVENTAIRE + "/congelations/" + congele + "/retraits"), "{\"quantite\": 2}")
                .andExpect(status().isNoContent());

        // Act
        ResultActions reponse = synchroniser(tablette, "SORTIE_CONGELATION", "sortie", sortie(congele, "4", lu));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.resultats[0].statut").value("CONFLIT"))
                .andExpect(jsonPath("$.resultats[0].conflit.modifieLe", notNullValue()));
        inventaire.envoyer(get(paquet), tablette, "").andExpect(jsonPath("$.congelation.auCongelateur[0].restantes").value(8.0));
    }

    @Test
    void doitInscrireUnLotRecuAvecSaPeremptionEtSonNumero() throws Exception {
        // Act
        ResultActions reponse = synchroniser(tablette, "INSCRIPTION_LOT", "lot", "{\"siteId\": \"" + inventaire.site + "\", \"denreeId\": \""
                + inventaire.farine + "\", \"quantite\": 5, \"uniteId\": \"" + inventaire.kg + "\", \"peremption\": \""
                + aujourdhui.plusDays(20) + "\", \"numero\": \"L-77\", \"lieuId\": \"" + scenario.congelateur + "\"}");

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.resultats[0].statut").value("APPLIQUEE"));
        inventaire.envoyer(get(ScenarioInventaire.INVENTAIRE + "/sites/" + inventaire.site + "/lots"))
                .andExpect(jsonPath("$.elements[?(@.numero == 'L-77')].quantiteRestante").value(5.0))
                .andExpect(jsonPath("$.elements[?(@.numero == 'L-77')].peremption").value(aujourdhui.plusDays(20).toString()));
    }

    @Test
    void doitRefuserUnLotSansQuantite() throws Exception {
        // Act
        ResultActions reponse = synchroniser(tablette, "INSCRIPTION_LOT", "lot", "{\"siteId\": \"" + inventaire.site + "\", \"denreeId\": \""
                + inventaire.farine + "\", \"peremption\": \"" + aujourdhui.plusDays(20) + "\"}");

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.resultats[0].statut").value("REFUSEE"))
                .andExpect(jsonPath("$.resultats[0].code", notNullValue()));
    }

    private ResultActions synchroniser(String jeton, String type, String champ, String contenu) throws Exception {
        return inventaire.envoyer(post(LOTS_SYNCHRONISES), jeton, "{\"operations\": [{\"operationId\": \"" + UUID.randomUUID()
                + "\", \"type\": \"" + type + "\", \"saisieLe\": \"" + Instant.now() + "\", \"" + champ + "\": " + contenu + "}]}");
    }

    private static String sortie(String congelation, String portions, Instant lu) {
        return "{\"congelationId\": \"" + congelation + "\", \"portions\": " + portions + ", \"luLe\": \"" + lu + "\"}";
    }
}
