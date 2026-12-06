package ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Part prévue des portions d'un repas qui iront à un mets, en pourcentage (deux décimales), son intervalle et son origine (VF-18) :
 * la part de son type de plat partagée également entre les mets de ce type offerts au repas (EF-23), ou des parts égales entre les
 * types offerts quand la popularité n'est pas estimée.
 */
public record PartMets(BigDecimal pourcentage, BigDecimal minimum, BigDecimal maximum, OriginePart origine) {

    private static final BigDecimal CENT = BigDecimal.valueOf(100);
    private static final int DECIMALES = 2;

    public PartMets {
        Objects.requireNonNull(pourcentage, "pourcentage");
        Objects.requireNonNull(minimum, "minimum");
        Objects.requireNonNull(maximum, "maximum");
        Objects.requireNonNull(origine, "origine");
        if (minimum.signum() < 0 || minimum.compareTo(maximum) > 0) {
            throw new IllegalArgumentException("Part incohérente : " + minimum + " à " + maximum);
        }
    }

    /** La part estimée du type, partagée entre les {@code metsDuType} mets de ce type offerts au repas. */
    public static PartMets duType(PartPopularite part, int metsDuType) {
        BigDecimal mets = BigDecimal.valueOf(positif(metsDuType));
        return new PartMets(partage(part.pourcentage(), mets), partage(part.minimum(), mets), partage(part.maximum(), mets),
                OriginePart.POPULARITE);
    }

    /** Des parts égales entre les {@code typesOfferts} types offerts, partagées entre les {@code metsDuType} mets du type. */
    public static PartMets egale(int typesOfferts, int metsDuType) {
        BigDecimal part = partage(partage(CENT, BigDecimal.valueOf(positif(typesOfferts))), BigDecimal.valueOf(positif(metsDuType)));
        return new PartMets(part, part, part, OriginePart.PARTS_EGALES);
    }

    /** La part en fraction (0 à 1) d'un pourcentage. */
    public static BigDecimal fraction(BigDecimal pourcentage) {
        return pourcentage.divide(CENT, DECIMALES + 2, RoundingMode.HALF_UP);
    }

    private static BigDecimal partage(BigDecimal valeur, BigDecimal diviseur) {
        return valeur.divide(diviseur, DECIMALES, RoundingMode.HALF_UP);
    }

    private static int positif(int nombre) {
        if (nombre < 1) {
            throw new IllegalArgumentException("Au moins un : " + nombre);
        }
        return nombre;
    }
}
