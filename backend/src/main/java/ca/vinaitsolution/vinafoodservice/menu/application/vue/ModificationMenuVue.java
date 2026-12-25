package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Remplacement tracé des choix d'un repas (EF-27) : repas, choix avant et après, motif, auteur (sujet) et instant. */
public record ModificationMenuVue(int jour, UUID typeRepasId, Choix choix, Optional<String> motif, String auteur, Instant le) {

    /** Mets avant et après, dans l'ordre servi, et leurs variantes servies (mets → rang d'ingrédient → denrée ; VF-89). */
    public record Choix(List<UUID> avant, List<UUID> apres, Map<UUID, Map<Integer, UUID>> variantesAvant,
                        Map<UUID, Map<Integer, UUID>> variantesApres) {

        public Choix {
            avant = List.copyOf(avant);
            apres = List.copyOf(apres);
            variantesAvant = Map.copyOf(variantesAvant);
            variantesApres = Map.copyOf(variantesApres);
        }

        /** Changement dont chaque mets est servi selon sa composition prévue. */
        public Choix(List<UUID> avant, List<UUID> apres) {
            this(avant, apres, Map.of(), Map.of());
        }
    }

    public ModificationMenuVue {
        Objects.requireNonNull(typeRepasId, "typeRepasId");
        Objects.requireNonNull(choix, "choix");
        Objects.requireNonNull(motif, "motif");
        Objects.requireNonNull(auteur, "auteur");
        Objects.requireNonNull(le, "le");
    }
}
