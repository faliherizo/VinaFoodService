package ca.vinaitsolution.vinafoodservice.prevision.api.dto;

import java.util.List;

/**
 * Facteur d'une popularité (ADR 0104) : source ({@code AUTRES_CHOIX}, {@code SITE}, {@code SAISON}, {@code CONTINGENT},
 * {@code CEDULE}, {@code HISTORIQUE}, {@code OBSERVATIONS}), critère retenu ou relâché, et ses valeurs.
 */
public record FacteurPopulariteReponse(String source, boolean retenu, List<String> valeurs) {
}
