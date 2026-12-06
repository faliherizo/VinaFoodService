package ca.vinaitsolution.vinafoodservice.pilotage.application.critere;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Ce qu'on surveille à des sites, lus en une fois (VF-34b) : échéances au plus tard tel jour ; denrées suivies et écart minimal du
 * dernier compte.
 */
public final class CriteresSurveillance {

    private CriteresSurveillance() {
    }

    /** Sites et dernier jour d'échéance retenu. */
    public record Echeances(Set<UUID> sites, LocalDate auPlusTard) {

        public Echeances {
            sites = Set.copyOf(sites);
            Objects.requireNonNull(auPlusTard, "auPlusTard");
        }
    }

    /**
     * Sites, denrées suivies (niveaux critiques, tous sites confondus) et écart minimal du dernier compte, en pourcentage (vide :
     * aucun écart retenu).
     */
    public record Positions(Set<UUID> sites, Set<UUID> denrees, Optional<Integer> ecartMinimumPourcentage) {

        public Positions {
            sites = Set.copyOf(sites);
            denrees = Set.copyOf(denrees);
            Objects.requireNonNull(ecartMinimumPourcentage, "ecartMinimumPourcentage");
        }
    }
}
