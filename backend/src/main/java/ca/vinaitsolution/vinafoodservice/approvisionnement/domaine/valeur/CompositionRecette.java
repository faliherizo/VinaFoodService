package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import java.util.List;
import java.util.Objects;

/** Composition prévue de la version active d'une recette : nom, portions de base (au moins 1) et ingrédients. */
public record CompositionRecette(RecetteId id, String nom, int portionsBase, List<IngredientRecette> ingredients) {

    public CompositionRecette {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(nom, "nom");
        if (portionsBase < 1) {
            throw new IllegalArgumentException("Portions de base non positives");
        }
        ingredients = List.copyOf(ingredients);
    }
}
