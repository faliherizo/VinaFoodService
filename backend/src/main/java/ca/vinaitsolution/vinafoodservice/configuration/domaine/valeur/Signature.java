package ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;

import java.time.Instant;
import java.util.Objects;

/** Qui a rédigé ou publié une version, et quand. */
public record Signature(Acteur acteur, Instant le) {

    public Signature {
        Objects.requireNonNull(acteur, "acteur");
        Objects.requireNonNull(le, "le");
    }
}
