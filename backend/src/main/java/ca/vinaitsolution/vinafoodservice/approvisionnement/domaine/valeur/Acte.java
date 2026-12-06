package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;

import java.time.Instant;
import java.util.Objects;

/** Acte daté d'une personne (préparer, soumettre, décider) : qui, et quand. */
public record Acte(Acteur par, Instant le) {

    public Acte {
        Objects.requireNonNull(par, "par");
        Objects.requireNonNull(le, "le");
    }
}
