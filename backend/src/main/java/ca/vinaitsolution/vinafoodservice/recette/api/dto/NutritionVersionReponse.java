package ca.vinaitsolution.vinafoodservice.recette.api.dto;

import java.util.List;

/** Valeur nutritive par portion d'une version (VF-05b) et les normes appliquées. */
public record NutritionVersionReponse(boolean uniteMasseDesignee, int portionsBase, String arrondi, String valeursQuotidiennes,
                                      List<NutrimentRecetteReponse> nutriments, List<IngredientExcluReponse> exclus) {
}
