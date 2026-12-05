package ca.vinaitsolution.vinafoodservice.recette.api.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * Un nutriment par portion : valeur au millième, valeur arrondie de l'étiquette, pourcentage de la valeur quotidienne
 * ({@code null} s'il n'en a pas), complétude et denrées dont l'apport manque.
 */
public record NutrimentRecetteReponse(String nutriment, String unite, BigDecimal parPortion, BigDecimal arrondie,
                                      Integer pourcentageValeurQuotidienne, boolean estComplet, List<String> denreesManquantes) {
}
