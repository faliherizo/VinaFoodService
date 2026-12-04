package ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'une cédule. */
public record CeduleId(UUID valeur) {

    public CeduleId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
