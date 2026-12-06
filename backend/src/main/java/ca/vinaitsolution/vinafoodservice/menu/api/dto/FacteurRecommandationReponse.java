package ca.vinaitsolution.vinafoodservice.menu.api.dto;

/** Facteur d'une recommandation (ADR 0104) : code stable (traduit par le client) et valeur. */
public record FacteurRecommandationReponse(String code, String valeur) {
}
