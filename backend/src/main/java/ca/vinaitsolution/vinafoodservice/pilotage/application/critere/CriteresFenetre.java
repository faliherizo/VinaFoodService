package ca.vinaitsolution.vinafoodservice.pilotage.application.critere;

import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Periode;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Sites lus (ceux de la portée) et période d'une lecture de faits (VF-24) ; repas dont la production est exclue des calculs par le
 * traitement d'une anomalie (VF-39, ADR 0167), que les portions servies écartent.
 */
public record CriteresFenetre(Set<UUID> sites, Periode periode, Set<RepasExclu> exclus) {

    /** Repas d'un type, à un site et à un jour. */
    public record RepasExclu(UUID site, LocalDate jour, UUID typeRepas) {

        public RepasExclu {
            Objects.requireNonNull(site, "site");
            Objects.requireNonNull(jour, "jour");
            Objects.requireNonNull(typeRepas, "typeRepas");
        }
    }

    public CriteresFenetre {
        sites = Set.copyOf(sites);
        Objects.requireNonNull(periode, "periode");
        exclus = Set.copyOf(exclus);
    }

    public CriteresFenetre(Set<UUID> sites, Periode periode) {
        this(sites, periode, Set.of());
    }
}
