package ca.vinaitsolution.vinafoodservice.integration.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;

import java.time.Instant;
import java.util.Objects;

/** Qui a agi et quand : dépôt ou application d'un lot. */
public record Trace(Acteur par, Instant le) {

    public Trace {
        Objects.requireNonNull(par, "par");
        Objects.requireNonNull(le, "le");
    }
}
