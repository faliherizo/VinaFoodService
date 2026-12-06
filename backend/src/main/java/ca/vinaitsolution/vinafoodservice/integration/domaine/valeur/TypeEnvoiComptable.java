package ca.vinaitsolution.vinafoodservice.integration.domaine.valeur;

/**
 * Fait envoyé au système comptable (VF-27) : engagement d'une commande émise (I7), demande de crédit ou de charge émise au fournisseur
 * (I9). Chacun exige la capacité qui l'assure.
 */
public enum TypeEnvoiComptable {
    ENGAGEMENT(CapaciteComptable.ENGAGEMENTS),
    DEMANDE_CREDIT(CapaciteComptable.DEMANDES),
    DEMANDE_CHARGE(CapaciteComptable.DEMANDES);

    private final CapaciteComptable capacite;

    TypeEnvoiComptable(CapaciteComptable capacite) {
        this.capacite = capacite;
    }

    public CapaciteComptable capacite() {
        return capacite;
    }
}
