package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.util.List;

/** Facteur de la popularité prévue d'un repas (ADR 0104) : source, critère retenu ou relâché, valeurs. */
public record FacteurPopulariteCycleReponse(String source, boolean retenu, List<String> valeurs) {
}
