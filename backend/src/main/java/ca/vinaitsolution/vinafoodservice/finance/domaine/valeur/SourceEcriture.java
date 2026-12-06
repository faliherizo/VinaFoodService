package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

/**
 * Fait qui a produit une écriture (VF-22) : commande envoyée, réception attestée, facture saisie, débours saisi, transfert reçu, demande
 * de crédit ou de charge émise. Avec l'identifiant du fait, la nature et le site, il rend une écriture unique (idempotence).
 */
public enum SourceEcriture {
    COMMANDE,
    RECEPTION,
    FACTURE,
    DEBOURS,
    TRANSFERT,
    DEMANDE
}
