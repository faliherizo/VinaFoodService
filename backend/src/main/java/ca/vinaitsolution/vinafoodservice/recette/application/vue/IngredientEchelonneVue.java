package ca.vinaitsolution.vinafoodservice.recette.application.vue;

import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Ingredient;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Ingrédient mis à l'échelle (EF-05) : son rang, sa saisie, sa denrée (absente si le catalogue ne la connaît plus), la quantité à
 * produire dans l'unité de la recette et, si une conversion existe, dans l'unité principale de la denrée.
 */
public record IngredientEchelonneVue(int rang, Ingredient ingredient, Optional<DenreeIngredientVue> denree,
                                     BigDecimal quantiteAProduire, Optional<BigDecimal> enUnitePrincipale) {
}
