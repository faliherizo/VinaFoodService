package ca.vinaitsolution.vinafoodservice.recette.domaine.valeur;

import java.util.List;

/** Valeur nutritive par portion d'un contenu, dans l'ordre de l'étiquette, et les ingrédients qui n'ont pas pu y entrer. */
public record NutritionCalculee(List<NutrimentCalcule> nutriments, List<IngredientExclu> exclus) {

    public NutritionCalculee {
        nutriments = List.copyOf(nutriments);
        exclus = List.copyOf(exclus);
    }
}
