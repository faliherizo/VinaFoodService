package ca.vinaitsolution.vinafoodservice.recette.domaine.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Portions;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Mise à l'échelle d'une recette (EF-05, ADR 0113) : chaque quantité est multipliée par les portions à produire puis divisée par
 * les portions de base, et <strong>arrondie une seule fois</strong> au millième (demi supérieur) ; le facteur n'est qu'indicatif.
 */
public final class MiseALEchelle {

    public static final int PORTIONS_MAX = 100_000;
    static final String PORTIONS_INVALIDES = "recette.echelle.portions-invalides";
    private static final int DECIMALES_QUANTITE = 3;
    private static final int DECIMALES_FACTEUR = 4;

    private final Portions base;
    private final int portions;

    private MiseALEchelle(Portions base, int portions) {
        this.base = Objects.requireNonNull(base, "base");
        this.portions = portions;
    }

    /** @throws ValidationEchouee sur {@code portions} hors de [1 ; {@value #PORTIONS_MAX}] */
    public static MiseALEchelle de(Portions base, int portions) {
        if (portions < 1 || portions > PORTIONS_MAX) {
            throw ValidationEchouee.surLeChamp("portions", PORTIONS_INVALIDES);
        }
        return new MiseALEchelle(base, portions);
    }

    public int portions() {
        return portions;
    }

    /** Portions à produire / portions de base, à quatre décimales. */
    public BigDecimal facteur() {
        return canonique(BigDecimal.valueOf(portions).divide(BigDecimal.valueOf(base.valeur()), DECIMALES_FACTEUR, RoundingMode.HALF_UP));
    }

    /** Quantité à produire dans l'unité de la recette. */
    public BigDecimal quantite(BigDecimal quantiteBase) {
        return echelonner(quantiteBase);
    }

    /** Quantité à produire dans l'unité principale de la denrée : quantité × facteur de conversion, mise à l'échelle. */
    public BigDecimal enUnitePrincipale(BigDecimal quantiteBase, BigDecimal facteurConversion) {
        return echelonner(quantiteBase.multiply(facteurConversion));
    }

    private BigDecimal echelonner(BigDecimal valeur) {
        return canonique(valeur.multiply(BigDecimal.valueOf(portions))
                .divide(BigDecimal.valueOf(base.valeur()), DECIMALES_QUANTITE, RoundingMode.HALF_UP));
    }

    private static BigDecimal canonique(BigDecimal valeur) {
        BigDecimal reduite = valeur.stripTrailingZeros();
        return reduite.scale() < 0 ? reduite.setScale(0) : reduite;
    }
}
