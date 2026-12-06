package ca.vinaitsolution.vinafoodservice.production.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;

import java.time.Instant;
import java.util.Objects;

/** Qui a enregistré une écriture, et quand. */
public record Saisie(Acteur par, Instant le) {

    public Saisie {
        Objects.requireNonNull(par, "par");
        Objects.requireNonNull(le, "le");
    }
}
