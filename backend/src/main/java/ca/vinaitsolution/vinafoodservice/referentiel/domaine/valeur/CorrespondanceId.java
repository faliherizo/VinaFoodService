package ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

public record CorrespondanceId(UUID valeur) {

    public CorrespondanceId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
