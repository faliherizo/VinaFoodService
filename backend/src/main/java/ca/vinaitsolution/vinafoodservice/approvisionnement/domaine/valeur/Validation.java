package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;

import java.time.Instant;
import java.util.Optional;
import java.util.Objects;

/**
 * Validation d'une commande (ADR 0122) : la dernière soumission (qui, quand) et la décision qui l'a suivie (qui, quand, commentaire
 * d'un retour). Vide tant que la commande n'a jamais été soumise.
 */
public record Validation(Optional<Acte> soumission, Optional<Acte> decision, Optional<Commentaire> commentaire) {

    public static final Validation AUCUNE = new Validation(Optional.empty(), Optional.empty(), Optional.empty());

    public Validation {
        Objects.requireNonNull(soumission, "soumission");
        Objects.requireNonNull(decision, "decision");
        Objects.requireNonNull(commentaire, "commentaire");
    }

    /** Nouvelle soumission : la décision et le commentaire précédents ne valent plus. */
    public static Validation soumise(Acteur par, Instant le) {
        return new Validation(Optional.of(new Acte(par, le)), Optional.empty(), Optional.empty());
    }

    public Validation decidee(Acteur par, Instant le, Optional<Commentaire> commentaireDuRetour) {
        return new Validation(soumission, Optional.of(new Acte(par, le)), commentaireDuRetour);
    }

    /** Vrai si cette personne a fait la dernière soumission. */
    public boolean estSoumisePar(Acteur acteur) {
        return soumission.map(Acte::par).filter(acteur::equals).isPresent();
    }
}
