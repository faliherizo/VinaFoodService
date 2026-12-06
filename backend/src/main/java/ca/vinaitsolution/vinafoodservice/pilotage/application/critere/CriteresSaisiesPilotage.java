package ca.vinaitsolution.vinafoodservice.pilotage.application.critere;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Saisies tracées d'un site, de l'instant {@code depuis} inclus à {@code jusqua} exclu (EF-63). */
public record CriteresSaisiesPilotage(UUID site, Instant depuis, Instant jusqua) {

    public CriteresSaisiesPilotage {
        Objects.requireNonNull(site, "site");
        Objects.requireNonNull(depuis, "depuis");
        Objects.requireNonNull(jusqua, "jusqua");
    }
}
