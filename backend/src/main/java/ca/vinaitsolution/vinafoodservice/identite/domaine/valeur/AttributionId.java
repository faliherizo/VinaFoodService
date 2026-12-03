package ca.vinaitsolution.vinafoodservice.identite.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

public record AttributionId(UUID valeur) {

    public AttributionId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
