package ca.vinaitsolution.vinafoodservice.integration.domaine.valeur;

/**
 * Données comptables reçues du connecteur financier (VF-27) : budgets (I7, quotidien), factures et paiements (I8, hebdomadaire).
 * Chacune exige la capacité du même nom.
 */
public enum TypeChargement {
    BUDGETS(CapaciteComptable.BUDGETS),
    FACTURES(CapaciteComptable.FACTURES),
    PAIEMENTS(CapaciteComptable.PAIEMENTS);

    private final CapaciteComptable capacite;

    TypeChargement(CapaciteComptable capacite) {
        this.capacite = capacite;
    }

    public CapaciteComptable capacite() {
        return capacite;
    }
}
