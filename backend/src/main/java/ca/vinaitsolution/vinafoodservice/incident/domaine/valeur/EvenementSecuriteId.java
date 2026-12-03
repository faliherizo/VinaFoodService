package ca.vinaitsolution.vinafoodservice.incident.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

public record EvenementSecuriteId(UUID valeur) {

    public EvenementSecuriteId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
