package ca.vinaitsolution.vinafoodservice.pilotage.api.dto;

import java.math.BigDecimal;

/** Attribution d'un écart (EF-16) : due aux prix, aux ingrédients (composition des recettes), aux recettes servies. */
public record AttributionVariationReponse(BigDecimal prix, BigDecimal ingredients, BigDecimal recettes) {
}
