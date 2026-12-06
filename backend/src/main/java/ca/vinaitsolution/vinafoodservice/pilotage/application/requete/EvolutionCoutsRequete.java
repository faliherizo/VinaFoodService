package ca.vinaitsolution.vinafoodservice.pilotage.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;

/**
 * Évolution d'un rapport (EF-16) : type de rapport, périodicité, un jour de la dernière période (aujourd'hui par défaut), nombre de
 * périodes (2 à 12, 6 par défaut) et site facultatif.
 */
public record EvolutionCoutsRequete(LocataireId locataire, Serie serie, Optional<LocalDate> jusquAu, OptionalInt nombre,
                                    Optional<UUID> site) {

    /** Type de rapport et périodicité, tels que reçus. */
    public record Serie(Optional<String> rapport, Optional<String> periodicite) {

        public Serie {
            Objects.requireNonNull(rapport, "rapport");
            Objects.requireNonNull(periodicite, "periodicite");
        }
    }

    public EvolutionCoutsRequete {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(serie, "serie");
        Objects.requireNonNull(jusquAu, "jusquAu");
        Objects.requireNonNull(nombre, "nombre");
        Objects.requireNonNull(site, "site");
    }
}
