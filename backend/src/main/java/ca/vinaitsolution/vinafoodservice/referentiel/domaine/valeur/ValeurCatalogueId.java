package ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

public record ValeurCatalogueId(UUID valeur) {

    public ValeurCatalogueId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
