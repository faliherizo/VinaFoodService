package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

/**
 * États d'une commande (VF-09, ADR 0122) : préparée en brouillon par le chef, soumise à la validation, puis validée et envoyée au
 * fournisseur ; un retour la ramène au brouillon. Les états de réception (VF-10) et de confirmation (VF-28) viendront ensuite.
 */
public enum EtatCommandeFournisseur {
    BROUILLON,
    A_VALIDER,
    ENVOYEE;

    /** Seul le brouillon se modifie : un bon envoyé est figé. */
    public boolean estModifiable() {
        return this == BROUILLON;
    }
}
