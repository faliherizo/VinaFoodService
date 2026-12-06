package ca.vinaitsolution.vinafoodservice.production.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Catégorie de perte, valeur du catalogue que le tenant désigne pour {@code production.categories-perte} (EF-46). */
public record CategoriePerteId(UUID valeur) {

    public CategoriePerteId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
