package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Trace d'un remplacement des choix d'un repas (EF-27) : avant, après (variantes servies comprises, VF-89), mets recommandés écartés
 * (VF-90), motif, auteur et instant ; jamais modifiée.
 */
public record ModificationMenu(RepasDuCycle repas, Changement changement, Optional<Motif> motif, Acte auteur) {

    /**
     * Choix avant et après le remplacement, variantes servies avant et après (VF-89) et mets placés par une recommandation que le
     * remplacement écarte (VF-90 : leur motif est exigé).
     */
    public record Changement(List<RecetteId> avant, List<RecetteId> apres, VariantesRepas variantesAvant, VariantesRepas variantesApres,
                             Set<RecetteId> recommandesEcartes) {

        public Changement {
            avant = List.copyOf(avant);
            apres = List.copyOf(apres);
            Objects.requireNonNull(variantesAvant, "variantesAvant");
            Objects.requireNonNull(variantesApres, "variantesApres");
            recommandesEcartes = Set.copyOf(recommandesEcartes);
        }

        /** Changement qui n'écarte aucun mets recommandé. */
        public Changement(List<RecetteId> avant, List<RecetteId> apres, VariantesRepas variantesAvant, VariantesRepas variantesApres) {
            this(avant, apres, variantesAvant, variantesApres, Set.of());
        }

        /** Changement de choix dont chaque mets est servi selon sa composition prévue. */
        public Changement(List<RecetteId> avant, List<RecetteId> apres) {
            this(avant, apres, VariantesRepas.AUCUNE, VariantesRepas.AUCUNE);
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
