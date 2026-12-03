package ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

public record UniteId(UUID valeur) {

    public UniteId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
