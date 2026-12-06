package ca.vinaitsolution.vinafoodservice.pilotage.application.critere;

import java.time.Instant;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/** Saisies tracées de ces sites, de l'instant {@code depuis} inclus à {@code jusqua} exclu, lues en une fois (EF-63, VF-34b). */
public record CriteresSaisiesPilotage(Set<UUID> sites, Instant depuis, Instant jusqua) {

    public CriteresSaisiesPilotage {
        sites = Set.copyOf(sites);
        Objects.requireNonNull(depuis, "depuis");
        Objects.requireNonNull(jusqua, "jusqua");
    }
}
