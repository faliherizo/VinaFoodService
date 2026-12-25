package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

/**
 * États enregistrés d'une commande (VF-09, VF-92 ; ADR 0122, 0206) : préparée en brouillon par le chef, soumise à la validation,
 * validée et envoyée au fournisseur, confirmée, ou annulée ; un retour la ramène au brouillon, un avenant à l'envoi. La réception et
 * l'échec d'un envoi ne sont pas des états : le statut affiché en est dérivé ({@link StatutCommandeFournisseur}).
 */
public enum EtatCommandeFournisseur {
    BROUILLON,
    A_VALIDER,
    ENVOYEE,
    CONFIRMEE,
    ANNULEE;

    /** Seul le brouillon se modifie : un bon envoyé ne change que par un avenant. */
    public boolean estModifiable() {
        return this == BROUILLON;
    }

    /** Le bon est émis et vaut toujours : envoyé ou confirmé (il se reçoit, compte en attente, est lu du fournisseur). */
    public boolean estEnvoyee() {
        return this == ENVOYEE || this == CONFIRMEE;
    }

    /** Toute commande non annulée s'annule (avant sa réception, que la commande vérifie). */
    public boolean estAnnulable() {
        return this != ANNULEE;
    }
}
