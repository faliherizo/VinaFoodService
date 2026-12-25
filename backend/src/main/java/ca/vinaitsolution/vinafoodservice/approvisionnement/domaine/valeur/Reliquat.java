package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

/**
 * Ce qui reste attendu d'une commande après l'attestation d'une de ses réceptions (VF-91, EF-41 ; ADR 0203) : rien (la réception solde
 * la commande, comme avant), le reliquat attendu (une réception suivante le recevra) ou le reliquat soldé, avec un motif.
 */
public enum Reliquat {
    AUCUN,
    ATTENDU,
    SOLDE
}
