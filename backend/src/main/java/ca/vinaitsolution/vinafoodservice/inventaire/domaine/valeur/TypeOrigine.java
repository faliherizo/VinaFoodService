package ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur;

/**
 * Ce qui a produit un mouvement hors d'une saisie directe : une prise d'inventaire terminée, ou un événement d'un autre module
 * (réception VF-10, production et pertes VF-13, traiteur, transfert intersites VF-23).
 */
public enum TypeOrigine {
    PRISE,
    RECEPTION,
    PRODUCTION,
    PERTE,
    TRAITEUR,
    TRANSFERT
}
