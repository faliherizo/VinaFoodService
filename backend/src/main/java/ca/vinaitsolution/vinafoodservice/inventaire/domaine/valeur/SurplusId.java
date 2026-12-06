package ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Surplus de production (module production, référence logique). */
public record SurplusId(UUID valeur) {

    public SurplusId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
