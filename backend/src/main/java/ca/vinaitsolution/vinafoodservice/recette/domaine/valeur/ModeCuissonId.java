package ca.vinaitsolution.vinafoodservice.recette.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Mode de cuisson, valeur du catalogue désigné pour le rôle {@code recette.modes-cuisson} (ADR 0005). */
public record ModeCuissonId(UUID valeur) {

    public ModeCuissonId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
