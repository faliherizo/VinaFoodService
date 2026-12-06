package ca.vinaitsolution.vinafoodservice.integration.application.vue;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/**
 * Chargement de données comptables (VF-27) : données, déclenchement, début et fin, code de l'échec éventuel et compteurs (lues,
 * importées, déjà présentes, en quarantaine).
 */
public record ChargementComptableVue(UUID id, String type, String declenchement, PeriodeChargementVue periode, Optional<String> echec,
                                     CompteursChargementVue compteurs) {

    /** Début et fin. */
    public record PeriodeChargementVue(Instant debut, Instant fin) {
    }

    /** Lignes lues, importées, déjà présentes et mises en quarantaine. */
    public record CompteursChargementVue(int lues, int importees, int dejaPresentes, int rejetees) {
    }
}
