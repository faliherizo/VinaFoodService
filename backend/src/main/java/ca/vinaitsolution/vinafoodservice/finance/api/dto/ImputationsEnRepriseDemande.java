package ca.vinaitsolution.vinafoodservice.finance.api.dto;

/** Filtres de la file de reprise des imputations : état (EN_ATTENTE, REPRISE, ABANDONNEE), page. */
public record ImputationsEnRepriseDemande(String etat, Integer page, Integer taille) {
}
