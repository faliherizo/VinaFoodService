package ca.vinaitsolution.vinafoodservice.catalogue.application.vue;

import java.math.BigDecimal;
import java.util.Optional;

/** Nutriment déclaré, son unité et, s'il en a une, le pourcentage de la valeur quotidienne de la norme appliquée. */
public record NutrimentVue(String nutriment, BigDecimal quantite, String unite, Optional<Integer> pourcentageValeurQuotidienne) {
}
