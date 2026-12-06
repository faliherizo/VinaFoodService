package ca.vinaitsolution.vinafoodservice.prevision.api.dto;

import java.math.BigDecimal;

/**
 * Facteur d'une quantité recommandée (ADR 0104) : source, retenu ou non par le calcul, valeur (personnes, pourcentage, portions
 * par convive ou portions en surplus), effet en portions et services observés qui le fondent.
 */
public record FacteurQuantiteReponse(String source, boolean retenu, BigDecimal valeur, int effet, int observations) {
}
