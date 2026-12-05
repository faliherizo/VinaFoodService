package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Trace d'un remplacement des choix d'un repas (EF-27) : avant, après, motif, auteur et instant ; jamais modifiée. */
public record ModificationMenu(RepasDuCycle repas, Changement changement, Optional<Motif> motif, Validation.Evenement auteur) {

    /** Choix avant et après le remplacement. */
    public record Changement(List<RecetteId> avant, List<RecetteId> apres) {

        public Changement {
            avant = List.copyOf(avant);
            apres = List.copyOf(apres);
        }
    }

    public ModificationMenu {
        Objects.requireNonNull(repas, "repas");
        Objects.requireNonNull(changement, "changement");
        Objects.requireNonNull(motif, "motif");
        Objects.requireNonNull(auteur, "auteur");
    }

    public Acteur par() {
        return auteur.par();
    }

    public Instant le() {
        return auteur.le();
    }
}
