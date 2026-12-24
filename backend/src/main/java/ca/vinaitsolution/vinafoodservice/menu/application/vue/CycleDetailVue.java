package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Cycle, ses journées d'exception par jour du cycle, sa version (ADR 0040), ses repas composés (VF-08, par jour puis par type de
 * repas) et l'état de sa validation (ADR 0120).
 */
public record CycleDetailVue(CycleVue cycle, List<JourneeExceptionVue> exceptions, long version, List<RepasVue> repas,
                             ValidationVue validation) {

    /** Repas composé : ses mets, dans l'ordre servi, et la variante servie d'un mets (rang d'ingrédient → denrée ; VF-89). */
    public record RepasVue(int jour, UUID typeRepasId, List<UUID> choix, Map<UUID, Map<Integer, UUID>> variantes) {

        public RepasVue {
            Objects.requireNonNull(typeRepasId, "typeRepasId");
            choix = List.copyOf(choix);
            variantes = Map.copyOf(variantes);
        }

        /** Repas dont chaque mets est servi selon sa composition prévue. */
        public RepasVue(int jour, UUID typeRepasId, List<UUID> choix) {
            this(jour, typeRepasId, choix, Map.of());
        }
    }

    /** Dernière soumission, décision qui l'a suivie, commentaire d'un retour ; sujets des personnes, jamais leur nom. */
    public record ValidationVue(Optional<String> soumisPar, Optional<Instant> soumisLe, Optional<String> decidePar,
                                Optional<Instant> decideLe, Optional<String> commentaire) {
    }

    public CycleDetailVue {
        Objects.requireNonNull(cycle, "cycle");
        exceptions = List.copyOf(exceptions);
        repas = List.copyOf(repas);
        Objects.requireNonNull(validation, "validation");
    }
}
