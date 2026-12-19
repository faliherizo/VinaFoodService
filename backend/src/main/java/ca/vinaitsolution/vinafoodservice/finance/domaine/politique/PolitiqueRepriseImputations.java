package ca.vinaitsolution.vinafoodservice.finance.domaine.politique;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/**
 * Cadence de reprise des imputations en échec (VF-41, ADR 0169), sur les règles de la boîte d'envoi comptable (ADR 0161) : un essai
 * après 1, 2, 4, 8 puis 16 minutes ; au {@value #ESSAIS_MAX}e échec, l'imputation est abandonnée jusqu'à une relance.
 */
public final class PolitiqueRepriseImputations {

    public static final int ESSAIS_MAX = 6;
    private static final Duration PREMIER_DELAI = Duration.ofMinutes(1);

    private PolitiqueRepriseImputations() {
    }

    /** Prochain essai après le n-ième échec ({@code essais} ≥ 1) ; vide à partir du dernier, l'imputation étant abandonnée. */
    public static Optional<Instant> prochainEssai(int essais, Instant le) {
        if (essais < 1) {
            throw new IllegalArgumentException("au moins un échec");
        }
        if (essais >= ESSAIS_MAX) {
            return Optional.empty();
        }
        return Optional.of(le.plus(PREMIER_DELAI.multipliedBy(1L << (essais - 1))));
    }
}
