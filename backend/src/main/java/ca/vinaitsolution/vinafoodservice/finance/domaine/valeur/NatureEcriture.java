package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

/**
 * Nature d'une écriture du journal financier (EF-51) et ce qu'elle mouvemente : l'engagé (commandes envoyées non encore reçues ni
 * facturées), le réalisé (dépense constatée) et le solde à payer. Un débours, montant positif, réduit le solde à payer sans toucher au
 * réalisé. Invariant du domaine : les cumuls en dépendent.
 */
public enum NatureEcriture {
    ENGAGEMENT(true, false, false),
    COMPTE_A_PAYER(false, true, true),
    DEBOURS(false, false, true),
    CHARGE_INTERNE(false, true, false),
    AJUSTEMENT(false, true, true);

    private final boolean estEngagement;
    private final boolean estRealise;
    private final boolean estAPayer;

    NatureEcriture(boolean estEngagement, boolean estRealise, boolean estAPayer) {
        this.estEngagement = estEngagement;
        this.estRealise = estRealise;
        this.estAPayer = estAPayer;
    }

    public boolean estEngagement() {
        return estEngagement;
    }

    public boolean estRealise() {
        return estRealise;
    }

    /** Effet sur le solde à payer : le débours le réduit, les autres natures qui le touchent l'augmentent de leur montant signé. */
    public int sensAPayer() {
        if (!estAPayer) {
            return 0;
        }
        return this == DEBOURS ? -1 : 1;
    }
}
