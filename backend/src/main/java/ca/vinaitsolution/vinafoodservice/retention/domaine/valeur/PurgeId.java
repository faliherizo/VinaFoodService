package ca.vinaitsolution.vinafoodservice.retention.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

public record PurgeId(UUID valeur) {

    public PurgeId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
