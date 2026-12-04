package ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'un contingent du tenant. */
public record ContingentId(UUID valeur) {

    public ContingentId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
