package ca.vinaitsolution.vinafoodservice.integration.domaine.politique;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Résilience des échanges sortants (ADR 0157) : reprises à délai croissant (doublé à chaque essai, plafonné), nombre d'essais borné,
 * puis abandon visible et relançable ; disjoncteur ouvert après un nombre d'échecs consécutifs, pour une pause.
 */
public record PolitiqueResilience(Duration premierDelai, Duration delaiMaximal, int essaisMaximum, int seuilDisjoncteur,
                                  Duration pauseDisjoncteur) {

    /** 1, 2, 4, 8, 16 minutes puis abandon au sixième échec ; disjoncteur à 3 échecs, 15 minutes. */
    public static final PolitiqueResilience PAR_DEFAUT = new PolitiqueResilience(Duration.ofMinutes(1), Duration.ofMinutes(30), 6, 3,
            Duration.ofMinutes(15));

    public PolitiqueResilience {
        Objects.requireNonNull(premierDelai, "premierDelai");
        Objects.requireNonNull(delaiMaximal, "delaiMaximal");
        Objects.requireNonNull(pauseDisjoncteur, "pauseDisjoncteur");
        if (premierDelai.isNegative() || premierDelai.isZero() || delaiMaximal.compareTo(premierDelai) < 0 || essaisMaximum < 1
                || essaisMaximum > 20 || seuilDisjoncteur < 1 || pauseDisjoncteur.isNegative()) {
            throw new IllegalArgumentException("Politique de résilience incohérente");
        }
    }

    /** Instant du prochain essai après {@code essais} essais échoués ; vide quand les essais sont épuisés. */
    public Optional<Instant> prochainEssai(int essais, Instant echecLe) {
        if (essais >= essaisMaximum) {
            return Optional.empty();
        }
        Duration delai = premierDelai.multipliedBy(1L << Math.min(Math.max(essais - 1, 0), 20));
        return Optional.of(echecLe.plus(delai.compareTo(delaiMaximal) > 0 ? delaiMaximal : delai));
    }
}
