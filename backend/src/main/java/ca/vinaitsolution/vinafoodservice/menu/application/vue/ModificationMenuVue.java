package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Remplacement tracé des choix d'un repas (EF-27) : repas, choix avant et après, motif, auteur (sujet) et instant. */
public record ModificationMenuVue(int jour, UUID typeRepasId, Choix choix, Optional<String> motif, String auteur, Instant le) {

    /** Mets avant et après, dans l'ordre servi. */
    public record Choix(List<UUID> avant, List<UUID> apres) {

        public Choix {
            avant = List.copyOf(avant);
            apres = List.copyOf(apres);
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
