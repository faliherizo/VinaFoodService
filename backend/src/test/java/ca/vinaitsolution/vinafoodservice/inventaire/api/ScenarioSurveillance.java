package ca.vinaitsolution.vinafoodservice.inventaire.api;

import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire.EnregistrerMouvementGestionnaire;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tenant d'inventaire de {@link ScenarioLots} ouvert aux essais des modules qui lisent l'inventaire par ses ports publiés (alertes
 * VF-14) : lots, produits congelés, surplus et prise d'inventaire terminée, montés par l'API ou le point d'entrée applicatif.
 */
public final class ScenarioSurveillance {

    private final ScenarioLots lots;

    public ScenarioSurveillance(MockMvc mvc, EnregistrerMouvementGestionnaire entrees) {
        this.lots = new ScenarioLots(mvc, entrees);
    }

    public ScenarioSurveillance monter(Instant le) throws Exception {
        lots.monter(le);
        return this;
    }

    public UUID locataire() {
        return lots.inventaire.locataire;
    }

    public String jeton() {
        return lots.inventaire.jeton;
    }

    public String site() {
        return lots.inventaire.site;
    }

    public String farine() {
        return lots.inventaire.farine;
    }

    public String kg() {
        return lots.inventaire.kg;
    }

    /** Lot de farine en kg à la péremption donnée. */
    public void lot(String quantite, LocalDate peremption, Instant le) {
        lots.entreeEnLot(quantite, peremption, Optional.empty(), le);
    }

    /** Surplus de production du site (« Pâté chinois »). */
    public String surplus(JdbcClient proprietaire, String portions, LocalDate jour, LocalDate utiliserAuPlusTard) {
        return lots.surplus(proprietaire, portions, jour, utiliserAuPlusTard);
    }

    /** Farine congelée au jour donné (au plus sept jours en arrière) pour sept jours. */
    public String congeler(String quantite, LocalDate congeleLe) throws Exception {
        String septJours = lots.inventaire.valeur(lots.durees, "P7D", "2026-01-01");
        return ScenarioInventaire.idCree(lots.inventaire.envoyer(post(ScenarioInventaire.INVENTAIRE + "/sites/" + site()
                + "/congelations"), "{\"denreeId\": \"" + farine() + "\", \"quantite\": " + quantite + ", \"uniteId\": \"" + kg()
                + "\", \"congeleLe\": \"" + congeleLe + "\", \"dureeId\": \"" + septJours + "\", \"lieuId\": \""
                + lots.congelateur + "\"}"));
    }

    /** Prise d'inventaire de la farine comptée à la quantité donnée en kg, écart confirmé, puis terminée. */
    public void compter(String quantite) throws Exception {
        String prise = ScenarioInventaire.idCree(lots.inventaire.envoyer(post(ScenarioInventaire.INVENTAIRE + "/sites/" + site()
                + "/prises"), "{\"periodiciteId\": \"" + lots.inventaire.hebdomadaire + "\"}"));
        String prises = ScenarioInventaire.INVENTAIRE + "/prises/" + prise;
        lots.inventaire.envoyer(put(prises + "/lignes/" + farine()), "{\"quantite\": " + quantite + ", \"uniteId\": \"" + kg()
                + "\", \"confirme\": true}").andExpect(status().isOk());
        lots.inventaire.envoyer(post(prises + "/terminer")).andExpect(status().isOk());
    }

    public ResultActions envoyer(MockHttpServletRequestBuilder requete, String porteur, String corps) throws Exception {
        return lots.inventaire.envoyer(requete, porteur, corps);
    }
}
