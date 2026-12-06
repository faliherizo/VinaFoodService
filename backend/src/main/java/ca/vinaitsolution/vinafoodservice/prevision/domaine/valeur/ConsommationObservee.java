package ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;
import java.util.Optional;

/**
 * Consommation observée d'un repas d'un site (VF-18) : les portions servies (production, VF-13) et les présences réelles (VF-16)
 * des services passés où les deux sont saisis, et leur nombre. Le rapport des deux est le nombre de portions servies par convive.
 */
public record ConsommationObservee(BigDecimal servies, int presences, int observations) {

    private static final int DECIMALES = 4;

    public ConsommationObservee {
        Objects.requireNonNull(servies, "servies");
        if (servies.signum() < 0 || presences < 0 || observations < 0) {
            throw new IllegalArgumentException("Consommation négative");
        }
    }

    public static ConsommationObservee aucune() {
        return new ConsommationObservee(BigDecimal.ZERO, 0, 0);
    }

    /** Portions servies par convive, s'il y a au moins {@code minimum} services observés avec des présences. */
    public Optional<BigDecimal> parConvive(MinimumQuantites minimum) {
        if (observations < minimum.valeur() || presences == 0) {
            return Optional.empty();
        }
        return Optional.of(servies.divide(BigDecimal.valueOf(presences), DECIMALES, RoundingMode.HALF_UP));
    }
}
