package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

/**
 * Fait qui a produit une écriture (VF-22) : commande envoyée, réception attestée, facture saisie, débours saisi, transfert reçu, demande
 * de crédit ou de charge émise, service de traiteur servi (ADR 0176), réponse du fournisseur qui refuse une demande ou n'en accepte
 * qu'une partie (contrepassation de l'écart, ADR 0209). Avec l'identifiant du fait, la nature et le site, il rend une écriture unique
 * (idempotence).
 */
public enum SourceEcriture {
    COMMANDE,
    RECEPTION,
    FACTURE,
    DEBOURS,
    TRANSFERT,
    DEMANDE,
    TRAITEUR,
    REPONSE
}
