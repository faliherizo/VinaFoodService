package ca.vinaitsolution.vinafoodservice.integration.domaine.valeur;

import java.util.EnumSet;
import java.util.Set;

import static ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CollectionOData.BUDGETS;
import static ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CollectionOData.DEMANDES;
import static ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CollectionOData.ENGAGEMENTS;
import static ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CollectionOData.FACTURES;
import static ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CollectionOData.LIGNES_FACTURE;
import static ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CollectionOData.PAIEMENTS;

/**
 * Champ logique lu ou écrit par le connecteur SAP BTP (VF-47, ADR 0175) : son nom par défaut (hypothèses H3 à H5 de VF-27) et les
 * collections où il figure ; deux champs d'une même collection ne peuvent porter le même nom distant.
 */
public enum ChampOData {
    DOCUMENT("Document", EnumSet.of(BUDGETS, FACTURES, PAIEMENTS)),
    CENTRE_COUTS("CostCenter", EnumSet.of(BUDGETS, ENGAGEMENTS, DEMANDES)),
    EXERCICE("FiscalYear", EnumSet.of(BUDGETS)),
    MONTANTS_MENSUELS("MonthlyAmounts", EnumSet.of(BUDGETS)),
    DEVISE("Currency", EnumSet.of(BUDGETS, FACTURES, ENGAGEMENTS, DEMANDES)),
    FOURNISSEUR("Supplier", EnumSet.of(FACTURES, PAIEMENTS, ENGAGEMENTS, DEMANDES)),
    NUMERO_FACTURE("InvoiceNumber", EnumSet.of(FACTURES, PAIEMENTS)),
    DATE_FACTURE("DocumentDate", EnumSet.of(FACTURES)),
    COMMANDE("PurchaseOrder", EnumSet.of(FACTURES)),
    ARTICLE("Material", EnumSet.of(LIGNES_FACTURE)),
    QUANTITE("Quantity", EnumSet.of(LIGNES_FACTURE)),
    PRIX_NET("NetPrice", EnumSet.of(LIGNES_FACTURE)),
    DATE_PAIEMENT("PaymentDate", EnumSet.of(PAIEMENTS)),
    MONTANT("Amount", EnumSet.of(PAIEMENTS, ENGAGEMENTS, DEMANDES)),
    REFERENCE("Reference", EnumSet.of(ENGAGEMENTS, DEMANDES)),
    NATURE("Nature", EnumSet.of(ENGAGEMENTS, DEMANDES)),
    DATE_IMPUTATION("PostingDate", EnumSet.of(ENGAGEMENTS, DEMANDES));

    private final NomOData parDefaut;
    private final Set<CollectionOData> collections;

    ChampOData(String parDefaut, Set<CollectionOData> collections) {
        this.parDefaut = new NomOData(parDefaut);
        this.collections = Set.copyOf(collections);
    }

    public NomOData parDefaut() {
        return parDefaut;
    }

    public boolean figureDans(CollectionOData collection) {
        return collections.contains(collection);
    }
}
