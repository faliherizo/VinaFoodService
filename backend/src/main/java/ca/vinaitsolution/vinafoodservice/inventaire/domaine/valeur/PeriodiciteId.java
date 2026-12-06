package ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Périodicité d'une prise d'inventaire (valeur du catalogue que le tenant désigne, ADR 0005). */
public record PeriodiciteId(UUID valeur) {

    public PeriodiciteId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
