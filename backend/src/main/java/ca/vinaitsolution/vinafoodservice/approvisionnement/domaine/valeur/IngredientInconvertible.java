package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import java.util.Objects;

/** Ingrédient d'une recette servie dont l'unité ne se convertit pas dans l'unité principale de sa denrée (ADR 0108) : nommé, jamais compté à zéro. */
public record IngredientInconvertible(RecetteId recette, DenreeId denree) {

    public IngredientInconvertible {
        Objects.requireNonNull(recette, "recette");
        Objects.requireNonNull(denree, "denree");
    }
}
