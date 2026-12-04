package ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'une région du tenant. */
public record RegionId(UUID valeur) {

    public RegionId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
