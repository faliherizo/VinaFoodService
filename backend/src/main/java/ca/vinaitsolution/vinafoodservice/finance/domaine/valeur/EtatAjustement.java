package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

/**
 * Cycle de vie d'une demande de crédit ou de charge (ADR 0147) : préparée en brouillon, émise au fournisseur, acceptée ou refusée par
 * lui (avec son motif), puis réglée une fois le crédit ou la charge porté au compte.
 */
public enum EtatAjustement {
    BROUILLON,
    EMISE,
    ACCEPTEE,
    REFUSEE,
    REGLEE
}
