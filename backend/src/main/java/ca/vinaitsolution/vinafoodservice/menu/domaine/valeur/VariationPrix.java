package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.Objects;
import java.util.UUID;

/** Faire varier le prix d'une denrée de {@value #MINIMUM} à {@value #MAXIMUM} % : le coût unitaire de l'offre retenue au site. */
public record VariationPrix(UUID denree, BigDecimal pourcentage) implements Variation {

    public static final String NATURE = "prix";
    public static final int MINIMUM = -90;
    public static final int MAXIMUM = 500;
    public static final String HORS_BORNES = "menu.simulation.prix-hors-bornes";
    private static final BigDecimal CENT = BigDecimal.valueOf(100);

    public VariationPrix {
        Objects.requireNonNull(denree, "denree");
        Objects.requireNonNull(pourcentage, "pourcentage");
        if (pourcentage.compareTo(BigDecimal.valueOf(MINIMUM)) < 0 || pourcentage.compareTo(BigDecimal.valueOf(MAXIMUM)) > 0) {
            throw ValidationEchouee.surLeChamp("valeur", HORS_BORNES);
        }
    }

    @Override
    public String nature() {
        return NATURE;
    }

    /** Facteur multiplicatif du prix. */
    public BigDecimal facteur() {
        return BigDecimal.ONE.add(pourcentage.divide(CENT, MathContext.DECIMAL128));
    }
}
