package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.Objects;

/**
 * Fixer la part d'un mets parmi les choix de chaque repas qui le sert (0 à 100 %) : sa popularité supposée. Les autres choix se
 * partagent le reste à parts égales (ADR 0121, 0151).
 */
public record VariationPart(RecetteId mets, BigDecimal pourcentage) implements Variation {

    public static final String NATURE = "part";
    public static final String HORS_BORNES = "menu.simulation.part-hors-bornes";
    private static final BigDecimal CENT = BigDecimal.valueOf(100);

    public VariationPart {
        Objects.requireNonNull(mets, "mets");
        Objects.requireNonNull(pourcentage, "pourcentage");
        if (pourcentage.signum() < 0 || pourcentage.compareTo(CENT) > 0) {
            throw ValidationEchouee.surLeChamp("valeur", HORS_BORNES);
        }
    }

    @Override
    public String nature() {
        return NATURE;
    }

    /** La part, de 0 à 1. */
    public BigDecimal part() {
        return pourcentage.divide(CENT, MathContext.DECIMAL128);
    }
}
