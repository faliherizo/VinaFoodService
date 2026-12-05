package ca.vinaitsolution.vinafoodservice.recette.application.vue;

import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.IngredientExclu;

import java.util.List;

/**
 * Valeur nutritive par portion d'une version, variante comprise (VF-05b) : sans unité « gramme » désignée, aucun nutriment. Les
 * normes d'arrondi et des valeurs quotidiennes sont nommées (ADR 0104).
 */
public record NutritionVersionVue(boolean uniteMasseDesignee, int portionsBase, String arrondi, String valeursQuotidiennes,
                                  List<NutrimentVersionVue> nutriments, List<IngredientExclu> exclus) {

    public NutritionVersionVue {
        nutriments = List.copyOf(nutriments);
        exclus = List.copyOf(exclus);
    }
}
