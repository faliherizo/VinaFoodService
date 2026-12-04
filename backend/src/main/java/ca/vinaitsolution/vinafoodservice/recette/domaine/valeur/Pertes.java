package ca.vinaitsolution.vinafoodservice.recette.domaine.valeur;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/** Pertes à la préparation et à la cuisson d'une recette (EF-04), d'où se déduit son rendement. */
public record Pertes(Perte preparation, Perte cuisson) {

    public static final Pertes AUCUNE = new Pertes(Perte.NULLE, Perte.NULLE);
    private static final BigDecimal CENT = new BigDecimal("100");

    public Pertes {
        Objects.requireNonNull(preparation, "preparation");
        Objects.requireNonNull(cuisson, "cuisson");
    }

    /** Rendement en % : (100 − préparation) × (100 − cuisson) / 100, à deux décimales (demi supérieur). */
    public BigDecimal rendement() {
        return CENT.subtract(preparation.pourcentage()).multiply(CENT.subtract(cuisson.pourcentage()))
                .divide(CENT, 2, RoundingMode.HALF_UP);
    }
}
