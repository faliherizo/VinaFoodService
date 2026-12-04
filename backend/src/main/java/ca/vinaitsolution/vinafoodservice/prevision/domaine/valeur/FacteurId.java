package ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'un facteur de prévision déclaré sur un site (VF-16). */
public record FacteurId(UUID valeur) {

    public FacteurId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
