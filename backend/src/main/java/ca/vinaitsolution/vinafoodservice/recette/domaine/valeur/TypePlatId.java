package ca.vinaitsolution.vinafoodservice.recette.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Type de plat, valeur du catalogue désigné pour le rôle {@code recette.types-plat} (ADR 0005). */
public record TypePlatId(UUID valeur) {

    public TypePlatId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
