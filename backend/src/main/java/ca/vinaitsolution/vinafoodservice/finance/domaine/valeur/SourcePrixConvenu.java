package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

/**
 * Provenance du prix de référence d'une ligne de facture (ADR 0104, facteur publié) : le prix convenu au contrat d'approvisionnement
 * en vigueur à la date de livraison, ou, à défaut, le prix de la liste du fournisseur en vigueur ce jour-là.
 */
public enum SourcePrixConvenu {
    CONTRAT,
    LISTE_PRIX
}
