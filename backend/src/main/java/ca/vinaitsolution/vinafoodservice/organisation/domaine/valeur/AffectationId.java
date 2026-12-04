package ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'une affectation d'un prestataire à un site. */
public record AffectationId(UUID valeur) {

    public AffectationId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
