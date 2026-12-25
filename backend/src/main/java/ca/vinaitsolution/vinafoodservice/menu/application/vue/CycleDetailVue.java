package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Cycle, ses journées d'exception par jour du cycle, sa version (ADR 0040), ses repas composés (VF-08, par jour puis par type de
 * repas), l'état de sa validation (ADR 0120) et son suivi (VF-90 : versions, commentaires par cellule, règles figées).
 */
public record CycleDetailVue(CycleVue cycle, List<JourneeExceptionVue> exceptions, long version, List<RepasVue> repas,
                             ValidationVue validation, SuiviVue suivi) {

    /**
     * Repas composé : ses mets, dans l'ordre servi, la variante servie d'un mets (rang d'ingrédient → denrée ; VF-89) et les mets
     * placés par une recommandation acceptée (VF-90).
     */
    public record RepasVue(int jour, UUID typeRepasId, List<UUID> choix, Map<UUID, Map<Integer, UUID>> variantes, Set<UUID> recommandes) {

        public RepasVue {
            Objects.requireNonNull(typeRepasId, "typeRepasId");
            choix = List.copyOf(choix);
            variantes = Map.copyOf(variantes);
            recommandes = Set.copyOf(recommandes);
        }

        /** Repas sans mets recommandé. */
        public RepasVue(int jour, UUID typeRepasId, List<UUID> choix, Map<UUID, Map<Integer, UUID>> variantes) {
            this(jour, typeRepasId, choix, variantes, Set.of());
        }
    }

    /** Dernière soumission, décision qui l'a suivie, commentaire général d'un retour ; sujets des personnes, jamais leur nom. */
    public record ValidationVue(Optional<String> soumisPar, Optional<Instant> soumisLe, Optional<String> decidePar,
                                Optional<Instant> decideLe, Optional<String> commentaire) {
    }

    /**
     * Suivi du cycle (VF-90) : sa place dans la suite des versions, les commentaires par cellule du dernier retour et l'instant où les
     * règles ont été figées à son approbation (absent : contrôlé par les règles actives).
     */
    public record SuiviVue(LigneeVue lignee, List<CommentaireCelluleVue> commentaires, Optional<Instant> reglesFigeesLe) {

        public static final SuiviVue PREMIERE_VERSION = new SuiviVue(LigneeVue.PREMIERE, List.of(), Optional.empty());

        public SuiviVue {
            Objects.requireNonNull(lignee, "lignee");
            commentaires = List.copyOf(commentaires);
            Objects.requireNonNull(reglesFigeesLe, "reglesFigeesLe");
        }
    }

    /**
     * Numéro de version, version précédente (et qui a créé celle-ci, quand ; sujet) et version suivante si elle existe ; vides pour une
     * première version, ou une version sans suivante.
     */
    public record LigneeVue(int numero, Optional<UUID> precedente, Optional<String> creeePar, Optional<Instant> creeeLe,
                            Optional<UUID> suivante) {

        public static final LigneeVue PREMIERE = new LigneeVue(1, Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty());
    }

    /** Commentaire de la gestion de contrats sur un repas d'un jour du cycle (VF-90). */
    public record CommentaireCelluleVue(int jour, UUID typeRepasId, String commentaire) {

        public CommentaireCelluleVue {
            Objects.requireNonNull(typeRepasId, "typeRepasId");
            Objects.requireNonNull(commentaire, "commentaire");
        }
    }

    public CycleDetailVue {
        Objects.requireNonNull(cycle, "cycle");
        exceptions = List.copyOf(exceptions);
        repas = List.copyOf(repas);
        Objects.requireNonNull(validation, "validation");
        Objects.requireNonNull(suivi, "suivi");
    }
}
