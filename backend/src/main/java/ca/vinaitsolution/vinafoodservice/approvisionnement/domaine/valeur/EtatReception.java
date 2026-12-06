package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

/**
 * États d'une réception (VF-10, ADR 0130) : en cours tant que le chef constate les articles livrés (reprenable), attestée ensuite —
 * figée, mise en inventaire et remboursement demandé.
 */
public enum EtatReception {
    EN_COURS,
    ATTESTEE
}
