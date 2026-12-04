package ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/** Examen d'une ligne en quarantaine : qui, quand, et le motif d'un rejet (absent pour une acceptation). */
public record Examen(Acteur auteur, Instant le, Optional<MotifRejet> motif) {

    public Examen {
        Objects.requireNonNull(auteur, "auteur");
        Objects.requireNonNull(le, "le");
        Objects.requireNonNull(motif, "motif");
    }
}
