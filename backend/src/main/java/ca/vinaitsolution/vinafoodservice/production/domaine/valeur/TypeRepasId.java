package ca.vinaitsolution.vinafoodservice.production.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Type de repas, valeur du catalogue que le tenant désigne pour {@code production.types-repas}. */
public record TypeRepasId(UUID valeur) {

    public TypeRepasId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
