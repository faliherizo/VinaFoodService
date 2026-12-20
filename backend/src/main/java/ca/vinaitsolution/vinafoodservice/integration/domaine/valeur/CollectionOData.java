package ca.vinaitsolution.vinafoodservice.integration.domaine.valeur;

/**
 * Collection OData lue ou écrite par le connecteur SAP BTP (VF-47, ADR 0175), avec son nom par défaut (hypothèse H1 de VF-27). Les
 * lignes de facture sont une propriété de navigation développée ({@code $expand}) de la collection des factures.
 */
public enum CollectionOData {
    BUDGETS("Budgets"),
    FACTURES("SupplierInvoices"),
    LIGNES_FACTURE("Items"),
    PAIEMENTS("SupplierPayments"),
    ENGAGEMENTS("Commitments"),
    DEMANDES("CreditChargeRequests");

    private final NomOData parDefaut;

    CollectionOData(String parDefaut) {
        this.parDefaut = new NomOData(parDefaut);
    }

    public NomOData parDefaut() {
        return parDefaut;
    }
}
