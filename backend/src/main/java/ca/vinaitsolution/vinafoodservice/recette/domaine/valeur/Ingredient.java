package ca.vinaitsolution.vinafoodservice.recette.domaine.valeur;

import java.util.Objects;
import java.util.Optional;

/** Ingrédient d'une version (EF-03) : une denrée du catalogue, sa quantité pour les portions de base, une précision facultative. */
public record Ingredient(DenreeId denree, Quantite quantite, Optional<Precision> precision) {

    public Ingredient {
        Objects.requireNonNull(denree, "denree");
        Objects.requireNonNull(quantite, "quantite");
        Objects.requireNonNull(precision, "precision");
    }
}
