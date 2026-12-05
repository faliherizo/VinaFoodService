package ca.vinaitsolution.vinafoodservice.recette.domaine.valeur;

import java.util.Objects;

/** Ingrédient du contenu effectif (variante comprise), à son rang, avec la denrée qui le pèse et le décrit. */
public record IngredientNutritif(int rang, Quantite quantite, DenreeNutritive denree) {

    public IngredientNutritif {
        Objects.requireNonNull(quantite, "quantite");
        Objects.requireNonNull(denree, "denree");
    }
}
