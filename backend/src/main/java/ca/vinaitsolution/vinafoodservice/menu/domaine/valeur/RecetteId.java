package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Mets servi : recette du bottin (référence logique vers le module recette). */
public record RecetteId(UUID valeur) {

    public RecetteId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
