package ca.vinaitsolution.vinafoodservice.finance.api.dto;

/** Filtres de la liste des taux de change : devise (code ISO 4217), page et taille. */
public record TauxChangeFiltreDemande(String devise, Integer page, Integer taille) {
}
