package ca.vinaitsolution.vinafoodservice.integration.application.vue;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/**
 * Chargement de données comptables (VF-27) : données, déclenchement, début et fin (et relecture complète, VF-41), code de l'échec
 * éventuel et compteurs (lues, importées, déjà présentes, en quarantaine).
 */
public record ChargementComptableVue(UUID id, String type, String declenchement, PeriodeChargementVue periode, Optional<String> echec,
                                     CompteursChargementVue compteurs) {

    /** Début et fin ; complet si l'échange a été relu en entier. */
    public record PeriodeChargementVue(Instant debut, Instant fin, boolean complet) {
    }

    /** Lignes lues, importées, déjà présentes et mises en quarantaine. */
    public record CompteursChargementVue(int lues, int importees, int dejaPresentes, int rejetees) {
    }
}
