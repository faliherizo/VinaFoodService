package ca.vinaitsolution.vinafoodservice.prevision.application.vue;

import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/** Présence réelle publiée d'un repas (VF-31) : jour, type de repas et nombre saisi en vigueur. */
public record PresenceReellePublieeVue(LocalDate jour, UUID typeRepasId, int nombre) {

    public PresenceReellePublieeVue {
        Objects.requireNonNull(jour, "jour");
        Objects.requireNonNull(typeRepasId, "typeRepasId");
    }
}
