package ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Prise d'inventaire. */
public record PriseId(UUID valeur) {

    public PriseId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
