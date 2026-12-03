package ca.vinaitsolution.vinafoodservice.commun.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Version courante d'un agrégat, son auteur et son instant (EF-03, ADR 0040). L'auteur est absent pour une donnée enregistrée avant
 * le suivi des versions.
 */
public record Revision(VersionAgregat version, Optional<Acteur> auteur, Instant le) {

    public Revision {
        Objects.requireNonNull(version, "version");
        Objects.requireNonNull(auteur, "auteur");
        Objects.requireNonNull(le, "le");
    }

    /** Première version d'un agrégat créé par cette personne. */
    public static Revision initiale(Acteur auteur, Instant le) {
        return new Revision(VersionAgregat.INITIALE, Optional.of(auteur), le);
    }

    /**
     * Révision qui succède à celle-ci.
     *
     * @throws ModificationConcurrente si la modification a été préparée sur une autre version que la version courante
     */
    public Revision succeder(Modification modification) {
        if (!version.equals(modification.versionLue())) {
            throw concurrente();
        }
        return new Revision(version.suivante(), Optional.of(modification.auteur()), modification.le());
    }

    /** Refus d'une écriture concurrente, nommant l'auteur et l'instant de cette révision. */
    public ModificationConcurrente concurrente() {
        return new ModificationConcurrente(auteur.map(Acteur::sujet), le);
    }
}
