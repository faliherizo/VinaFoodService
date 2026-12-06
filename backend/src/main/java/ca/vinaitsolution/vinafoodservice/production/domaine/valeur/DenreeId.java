package ca.vinaitsolution.vinafoodservice.production.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Denrée perdue : référence logique vers le module catalogue. */
public record DenreeId(UUID valeur) {

    public DenreeId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
