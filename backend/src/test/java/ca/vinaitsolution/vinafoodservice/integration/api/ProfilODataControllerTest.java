package ca.vinaitsolution.vinafoodservice.integration.api;

import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Profil OData du connecteur comptable de bout en bout sur PostgreSQL réel (VF-47, EF-56, ENF-04 ; ADR 0175) : défaut en version 0,
 * remplacement sur la version lue, refus d'un nom invalide ou en double, version dépassée, refus par défaut. Données FICTIVES.
 */
class ProfilODataControllerTest extends IntegrationPostgres {

    private static final String PROFIL = "/api/v1/integration/financier/connecteur/profil";
    private static final String CHAMPS = """
            "champs":{"DOCUMENT":"Document","CENTRE_COUTS":"KOSTL","EXERCICE":"FiscalYear","MONTANTS_MENSUELS":"MonthlyAmounts",
             "DEVISE":"Currency","FOURNISSEUR":"Supplier","NUMERO_FACTURE":"InvoiceNumber","DATE_FACTURE":"DocumentDate",
             "COMMANDE":"PurchaseOrder","ARTICLE":"Material","QUANTITE":"Quantity","PRIX_NET":"NetPrice","DATE_PAIEMENT":"PaymentDate",
             "MONTANT":"Amount","REFERENCE":"Reference","NATURE":"%s","DATE_IMPUTATION":"PostingDate"}""";
    private static final String COLLECTIONS = """
            "collections":{"BUDGETS":"%s","FACTURES":"SupplierInvoices","LIGNES_FACTURE":"Items","PAIEMENTS":"SupplierPayments",
             "ENGAGEMENTS":"Commitments","DEMANDES":"CreditChargeRequests"}""";

    private String administrateur;

    @BeforeEach
    void preparer() {
        administrateur = Jetons.porteur(UUID.randomUUID(), "integration.lire", "integration.connecter");
    }

    private static String profil(String budgets, String nature) {
        return "{" + COLLECTIONS.formatted(budgets) + "," + CHAMPS.formatted(nature)
                + ",\"filtreIncremental\":\"ChangedOn\",\"envoiSecret\":\"CORPS\"}";
    }

    @Test
    void doitRendreLeProfilParDefautEnVersionZero() throws Exception {
        // Act
        ResultActions lu = envoyer(get(PROFIL), administrateur);

        // Assert
        lu.andExpect(status().isOk()).andExpect(header().string(HttpHeaders.ETAG, "\"0\""))
                .andExpect(jsonPath("$.collections.BUDGETS").value("Budgets"))
                .andExpect(jsonPath("$.champs.CENTRE_COUTS").value("CostCenter"))
                .andExpect(jsonPath("$.filtreIncremental").value("LastChangeDateTime"))
                .andExpect(jsonPath("$.envoiSecret").value("BASIC")).andExpect(jsonPath("$.version").value(0));
    }

    @Test
    void doitRemplacerLeProfilSurLaVersionLuePuisRefuserLaVersionDepassee() throws Exception {
        // Act
        ResultActions remplace = envoyer(put(PROFIL).header(HttpHeaders.IF_MATCH, "\"0\""), administrateur, profil("ZBudgetsCds", "Nature"));

        // Assert
        remplace.andExpect(status().isOk()).andExpect(header().string(HttpHeaders.ETAG, "\"1\""))
                .andExpect(jsonPath("$.collections.BUDGETS").value("ZBudgetsCds")).andExpect(jsonPath("$.champs.CENTRE_COUTS").value("KOSTL"))
                .andExpect(jsonPath("$.envoiSecret").value("CORPS"));
        envoyer(get(PROFIL), administrateur).andExpect(jsonPath("$.filtreIncremental").value("ChangedOn"))
                .andExpect(jsonPath("$.version").value(1));
        envoyer(put(PROFIL).header(HttpHeaders.IF_MATCH, "\"0\""), administrateur, profil("Budgets", "Nature"))
                .andExpect(status().isConflict());
        envoyer(put(PROFIL), administrateur, profil("Budgets", "Nature")).andExpect(status().isPreconditionRequired());
    }

    @Test
    void doitRefuserUnNomInvalideOuEnDoubleEnNommantLeChamp() throws Exception {
        // Act
        ResultActions refus = envoyer(put(PROFIL).header(HttpHeaders.IF_MATCH, "\"0\""), administrateur,
                profil("Budgets?$top=1", "Nature"));

        // Assert
        refus.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("collections.BUDGETS"))
                .andExpect(jsonPath("$.erreurs[0].code").value("integration.profil.nom-invalide"));
        envoyer(put(PROFIL).header(HttpHeaders.IF_MATCH, "\"0\""), administrateur, profil("Budgets", "Reference"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("champs.NATURE"))
                .andExpect(jsonPath("$.erreurs[0].code").value("integration.profil.champ-en-double"));
    }

    @Test
    void doitReserverLeProfilALaPermissionDeConnecter() throws Exception {
        // Arrange
        String lecteur = Jetons.porteur(UUID.randomUUID(), "integration.lire");

        // Act
        ResultActions lu = envoyer(get(PROFIL), lecteur);

        // Assert
        lu.andExpect(status().isForbidden());
        envoyer(put(PROFIL).header(HttpHeaders.IF_MATCH, "\"0\""), lecteur, profil("Budgets", "Nature")).andExpect(status().isForbidden());
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, String jeton) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jeton));
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, String jeton, String corps) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON).content(corps));
    }
}
