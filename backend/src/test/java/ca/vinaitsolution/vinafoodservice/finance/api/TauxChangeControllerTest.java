package ca.vinaitsolution.vinafoodservice.finance.api;

import ca.vinaitsolution.vinafoodservice.cout.doublure.CoutJeuEssai;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.Collections;
import java.util.UUID;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Devise de tenue et taux de change de bout en bout sur PostgreSQL réel (VF-44, EF-51 ; ADR 0172) : ajout et liste des taux, refus
 * nommés par champ, devise de tenue figée par la première pièce, budget refusé hors devise de tenue, refus par défaut et isolation.
 */
class TauxChangeControllerTest extends IntegrationPostgres {

    private static final String FINANCE = "/api/v1/finance";
    private static final String TAUX = FINANCE + "/taux-change";
    private static final String PARAMETRES = FINANCE + "/parametres";

    private CoutJeuEssai jeu;
    private String parametrage;

    @BeforeEach
    void preparer() {
        jeu = new CoutJeuEssai(proprietaire()).preparer();
        parametrage = Jetons.porteur(jeu.locataire, "finance.parametrer", "finance.budget.lire", "finance.budget.saisir");
    }

    @Test
    void doitAjouterPuisListerLesTauxDuPlusRecentAuPlusAncien() throws Exception {
        // Arrange
        envoyer(post(TAUX), parametrage, taux("USD", "2026-11-01", "1.35")).andExpect(status().isCreated());

        // Act
        ResultActions ajout = envoyer(post(TAUX), parametrage, taux("USD", "2026-12-01", "1.3725"));

        // Assert
        ajout.andExpect(status().isCreated()).andExpect(header().string(HttpHeaders.LOCATION, startsWith(TAUX + "/")))
                .andExpect(jsonPath("$.id").isString());
        envoyer(get(TAUX).param("devise", "USD").param("taille", "1"), parametrage).andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.elements[0].devise").value("USD"))
                .andExpect(jsonPath("$.elements[0].dateEffet").value("2026-12-01"))
                .andExpect(jsonPath("$.elements[0].taux").value(1.3725))
                .andExpect(jsonPath("$.elements[0].source").value("SAISIE"))
                .andExpect(jsonPath("$.elements[0].ajoutePar").isString());
        envoyer(get(TAUX).param("devise", "EUR"), parametrage).andExpect(status().isOk()).andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void doitNommerChaqueChampRefuseEtRefuserParDefaut() throws Exception {
        // Arrange
        String lecteur = Jetons.porteur(jeu.locataire, "finance.budget.lire");
        String ailleurs = Jetons.porteur(UUID.randomUUID(), "finance.parametrer");
        envoyer(post(TAUX), parametrage, taux("USD", "2026-12-01", "1.30")).andExpect(status().isCreated());

        // Act
        ResultActions invalide = envoyer(post(TAUX), parametrage, "{\"devise\": \"CAD\", \"taux\": 0}");

        // Assert
        invalide.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[*].code").value(containsInAnyOrder("finance.taux.devise-tenue",
                        "finance.taux.date-requise", "finance.taux.taux-invalide")));
        envoyer(post(TAUX), parametrage, taux("ZZ", "2026-12-01", "1")).andExpect(status().isBadRequest());
        envoyer(get(TAUX), lecteur).andExpect(status().isForbidden());
        envoyer(post(TAUX), lecteur, taux("USD", "2026-12-01", "1.30")).andExpect(status().isForbidden());
        envoyer(get(TAUX), ailleurs).andExpect(status().isOk()).andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void doitFigerLaDeviseDeTenueDesLaPremierePieceEtRefuserUnBudgetDansUneAutreDevise() throws Exception {
        // Arrange
        envoyer(put(PARAMETRES).header(HttpHeaders.IF_MATCH, "\"0\""), parametrage, "{\"deviseTenue\": \"EUR\"}")
                .andExpect(status().isNoContent());
        envoyer(get(PARAMETRES), parametrage).andExpect(status().isOk()).andExpect(jsonPath("$.deviseTenue").value("EUR"));
        UUID prestataire = prestataire();

        // Act
        ResultActions horsTenue = envoyer(post(FINANCE + "/budgets"), parametrage, budget(prestataire, "\"CAD\""));

        // Assert
        horsTenue.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].code").value("finance.budget.devise-non-tenue"));
        envoyer(post(FINANCE + "/budgets"), parametrage, budget(prestataire, "null")).andExpect(status().isCreated());
        envoyer(get(FINANCE + "/budgets").param("exercice", "2026"), parametrage).andExpect(status().isOk())
                .andExpect(jsonPath("$.elements[0].devise").value("EUR"));
        envoyer(put(PARAMETRES).header(HttpHeaders.IF_MATCH, "\"1\""), parametrage, "{\"deviseTenue\": \"CAD\"}")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].code").value("finance.devise.tenue-figee"));
        envoyer(put(PARAMETRES).header(HttpHeaders.IF_MATCH, "\"1\""), parametrage, "{\"seuilApprobation\": 500}")
                .andExpect(status().isNoContent());
        envoyer(get(PARAMETRES), parametrage).andExpect(jsonPath("$.deviseTenue").value("EUR"));
    }

    private UUID prestataire() {
        UUID prestataire = UUID.randomUUID();
        proprietaire().sql("""
                INSERT INTO organisation.partenaire (locataire_id, id, nature, code, nom)
                VALUES (:t, :id, 'PRESTATAIRE', 'CUISINE', 'Cuisine boréale')
                """).param("t", jeu.locataire).param("id", prestataire).update();
        proprietaire().sql("""
                INSERT INTO organisation.affectation_site (locataire_id, id, partenaire_id, installation_id, debut)
                VALUES (:t, :id, :p, :site, DATE '2020-01-01')
                """).param("t", jeu.locataire).param("id", UUID.randomUUID()).param("p", prestataire).param("site", jeu.site).update();
        return prestataire;
    }

    private String budget(UUID prestataire, String devise) {
        return """
                {"siteId": "%s", "prestataireId": "%s", "exercice": 2026, "montants": [%s], "devise": %s}
                """.formatted(jeu.site, prestataire, String.join(", ", Collections.nCopies(12, "100")), devise);
    }

    private static String taux(String devise, String date, String taux) {
        return """
                {"devise": "%s", "dateEffet": "%s", "taux": %s}
                """.formatted(devise, date, taux);
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, String jeton) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jeton));
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, String jeton, String corps) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON).content(corps));
    }
}
