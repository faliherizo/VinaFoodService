package ca.vinaitsolution.vinafoodservice.recette.application.vue;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Un nutriment par portion : valeur au millième, valeur arrondie pour l'étiquette, pourcentage de la valeur quotidienne s'il en a
 * une, complétude et denrées dont l'apport manque.
 */
public record NutrimentVersionVue(String nutriment, String unite, BigDecimal parPortion, BigDecimal arrondie,
                                  Optional<Integer> pourcentageValeurQuotidienne, boolean estComplet, List<String> denreesManquantes) {

    public NutrimentVersionVue {
        denreesManquantes = List.copyOf(denreesManquantes);
    }
}
