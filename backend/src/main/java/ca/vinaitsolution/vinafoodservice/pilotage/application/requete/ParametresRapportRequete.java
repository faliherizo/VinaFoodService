package ca.vinaitsolution.vinafoodservice.pilotage.application.requete;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Paramètres d'un rapport tels que reçus (VF-24) : type de rapport, périodicité, un jour de la période A et un de la période B
 * (facultative), axe de consolidation et site facultatif (sinon tous les sites lisibles). Validés ensemble, par champ.
 */
public record ParametresRapportRequete(Optional<String> rapport, Optional<String> periodicite, Periodes periodes, Optional<String> axe,
                                       Optional<UUID> site) {

    /** Un jour de chaque période demandée. */
    public record Periodes(Optional<LocalDate> a, Optional<LocalDate> b) {

        public Periodes {
            Objects.requireNonNull(a, "a");
            Objects.requireNonNull(b, "b");
        }
    }

    public ParametresRapportRequete {
        Objects.requireNonNull(rapport, "rapport");
        Objects.requireNonNull(periodicite, "periodicite");
        Objects.requireNonNull(periodes, "periodes");
        Objects.requireNonNull(axe, "axe");
        Objects.requireNonNull(site, "site");
    }
}
