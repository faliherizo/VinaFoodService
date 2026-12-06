package ca.vinaitsolution.vinafoodservice.pilotage.application.critere;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Ce qu'on surveille à un site : échéances au plus tard tel jour ; denrées suivies et écart minimal du dernier compte. */
public final class CriteresSurveillance {

    private CriteresSurveillance() {
    }

    /** Site et dernier jour d'échéance retenu. */
    public record Echeances(UUID site, LocalDate auPlusTard) {

        public Echeances {
            Objects.requireNonNull(site, "site");
            Objects.requireNonNull(auPlusTard, "auPlusTard");
        }
    }

    /** Site, denrées suivies (niveaux critiques) et écart minimal du dernier compte, en pourcentage (vide : aucun écart retenu). */
    public record Positions(UUID site, Set<UUID> denrees, Optional<Integer> ecartMinimumPourcentage) {

        public Positions {
            Objects.requireNonNull(site, "site");
            denrees = Set.copyOf(denrees);
            Objects.requireNonNull(ecartMinimumPourcentage, "ecartMinimumPourcentage");
        }
    }
}
