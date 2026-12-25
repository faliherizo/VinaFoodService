package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

/**
 * Origine de la confirmation d'un bon (VF-92 ; ADR 0206) : consignée par une personne du client qui a reçu l'accord du fournisseur
 * hors de la plateforme, ou donnée par le fournisseur dans son espace (VF-93).
 */
public enum OrigineConfirmation {
    INTERNE,
    FOURNISSEUR
}
