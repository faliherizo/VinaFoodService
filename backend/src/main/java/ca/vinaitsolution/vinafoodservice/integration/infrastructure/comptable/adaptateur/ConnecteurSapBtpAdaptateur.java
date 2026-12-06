package ca.vinaitsolution.vinafoodservice.integration.infrastructure.comptable.adaptateur;

import ca.vinaitsolution.vinafoodservice.integration.application.port.PasserelleComptable;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.BudgetExterneVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.EcritureSortanteVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.FactureExterneVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.PaiementExterneVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ConnecteurComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CodeProtocole;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.http.ClientODataComptable;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Plateforme d'intégration SAP BTP vers SAP S/4 en OData v4 (protocole {@value #CODE} ; ENF-04, I7 à I9 ; ADR 0161). La spécification du
 * client est inconnue (Q-06) : ensembles et champs sont des hypothèses consignées dans l'ADR et la fiche VF-27, de sorte qu'un changement
 * ne touche que cette classe et les correspondances. Une valeur absente ou d'un autre type que prévu est rendue vide : la ligne ira en
 * quarantaine avec son motif, sans bloquer les autres.
 */
public class ConnecteurSapBtpAdaptateur implements PasserelleComptable {

    public static final String CODE = "sap-btp-odata";
    static final String BUDGETS = "Budgets";
    static final String FACTURES = "SupplierInvoices?$expand=Items";
    static final String PAIEMENTS = "SupplierPayments";
    static final String ENGAGEMENTS = "Commitments";
    static final String DEMANDES = "CreditChargeRequests";

    private final ClientODataComptable odata;

    public ConnecteurSapBtpAdaptateur(ClientODataComptable odata) {
        this.odata = odata;
    }

    @Override
    public CodeProtocole protocole() {
        return new CodeProtocole(CODE);
    }

    @Override
    public boolean exigeAdresse() {
        return true;
    }

    @Override
    public List<BudgetExterneVue> budgets(ConnecteurComptable connecteur, Optional<Instant> depuis) {
        return odata.lire(connecteur, BUDGETS, depuis).stream().map(ligne -> new BudgetExterneVue(texte(ligne, "Document"),
                texte(ligne, "CostCenter"), ligne.path("FiscalYear").isInt() ? ligne.path("FiscalYear").intValue() : 0,
                montants(ligne.path("MonthlyAmounts")), texte(ligne, "Currency"))).toList();
    }

    @Override
    public List<FactureExterneVue> factures(ConnecteurComptable connecteur, Optional<Instant> depuis) {
        return odata.lire(connecteur, FACTURES, depuis).stream().map(ligne -> new FactureExterneVue(texte(ligne, "Document"),
                texte(ligne, "Supplier"), new FactureExterneVue.PieceFactureExterne(texte(ligne, "InvoiceNumber"),
                date(ligne, "DocumentDate"), texte(ligne, "PurchaseOrder"), texte(ligne, "Currency")), articles(ligne.path("Items"))))
                .toList();
    }

    @Override
    public List<PaiementExterneVue> paiements(ConnecteurComptable connecteur, Optional<Instant> depuis) {
        return odata.lire(connecteur, PAIEMENTS, depuis).stream().map(ligne -> new PaiementExterneVue(texte(ligne, "Document"),
                texte(ligne, "Supplier"), texte(ligne, "InvoiceNumber"), date(ligne, "PaymentDate"), decimal(ligne.path("Amount"))))
                .toList();
    }

    @Override
    public void envoyer(ConnecteurComptable connecteur, EcritureSortanteVue ecriture) {
        Map<String, Object> ligne = new LinkedHashMap<>();
        ligne.put("Reference", ecriture.reference());
        ligne.put("Nature", ecriture.nature());
        ligne.put("CostCenter", ecriture.imputation().centreCouts());
        ligne.put("Supplier", ecriture.imputation().fournisseur());
        ligne.put("PostingDate", ecriture.imputation().date().toString());
        ligne.put("Amount", ecriture.somme().montant().toPlainString());
        ligne.put("Currency", ecriture.somme().devise());
        odata.ecrire(connecteur, "ENGAGEMENT".equals(ecriture.nature()) ? ENGAGEMENTS : DEMANDES, ecriture.cleIdempotence(), ligne);
    }

    @Override
    public void tester(ConnecteurComptable connecteur) {
        odata.tester(connecteur);
    }

    private static List<FactureExterneVue.ArticleFactureExterne> articles(JsonNode articles) {
        List<FactureExterneVue.ArticleFactureExterne> lus = new ArrayList<>();
        for (JsonNode article : articles) {
            lus.add(new FactureExterneVue.ArticleFactureExterne(texte(article, "Material"), decimal(article.path("Quantity")),
                    decimal(article.path("NetPrice"))));
        }
        return lus;
    }

    private static List<BigDecimal> montants(JsonNode montants) {
        List<BigDecimal> lus = new ArrayList<>();
        montants.forEach(montant -> lus.add(decimal(montant)));
        return lus;
    }

    private static String texte(JsonNode ligne, String champ) {
        JsonNode valeur = ligne.path(champ);
        return valeur.isString() ? valeur.asString() : null;
    }

    private static LocalDate date(JsonNode ligne, String champ) {
        try {
            return Optional.ofNullable(texte(ligne, champ)).map(LocalDate::parse).orElse(null);
        } catch (DateTimeParseException illisible) {
            return null;
        }
    }

    /** Décimal OData : nombre JSON, ou texte (en-tête {@code IEEE754Compatible=true}) ; autre chose : absent. */
    private static BigDecimal decimal(JsonNode valeur) {
        if (valeur.isNumber()) {
            return valeur.decimalValue();
        }
        try {
            return valeur.isString() ? new BigDecimal(valeur.asString()) : null;
        } catch (NumberFormatException illisible) {
            return null;
        }
    }
}
