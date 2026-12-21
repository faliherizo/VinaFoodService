package ca.vinaitsolution.vinafoodservice.integration.application.vue;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Lot de reprise tel qu'il s'affiche : identifiant, numéro (« L-0012 »), type de données, option d'activation, date d'ouverture
 * saisie, état, compteurs, instants du dépôt et de la dernière application, nombre d'applications et version (ADR 0040). L'auteur
 * n'est pas publié : le journal de configuration le garde.
 */
public record LotRepriseVue(UUID id, int numero, String type, boolean activer, Optional<LocalDate> dateOuverture, String etat,
                            CompteursLotVue compteurs, Instants instants, long version) {

    /** Dépôt, dernière application (absente avant la première) et nombre d'applications. */
    public record Instants(Instant deposeLe, Optional<Instant> appliqueLe, int applications) {

        public Instants {
            Objects.requireNonNull(deposeLe, "deposeLe");
            Objects.requireNonNull(appliqueLe, "appliqueLe");
        }
    }
}
