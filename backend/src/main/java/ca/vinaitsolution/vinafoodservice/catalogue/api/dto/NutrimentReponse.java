package ca.vinaitsolution.vinafoodservice.catalogue.api.dto;

import java.math.BigDecimal;

/** Nutriment déclaré ; {@code pourcentageValeurQuotidienne} nul quand la norme n'en fixe pas. */
public record NutrimentReponse(String nutriment, BigDecimal quantite, String unite, Integer pourcentageValeurQuotidienne) {
}
