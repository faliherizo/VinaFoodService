package ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

public record CatalogueId(UUID valeur) {

    public CatalogueId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
