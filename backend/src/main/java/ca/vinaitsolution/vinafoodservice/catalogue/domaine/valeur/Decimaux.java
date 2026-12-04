package ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur;

import java.math.BigDecimal;

/** Règle partagée des décimaux du catalogue (ADR 0103) : jamais de flottant, une borne et un nombre de décimales significatives. */
final class Decimaux {

    private Decimaux() {
    }

    /** Vrai si {@code valeur} est dans ]0, maximum] (ou [0, maximum] si {@code zeroAdmis}) avec au plus {@code decimales} décimales. */
    static boolean estAdmis(BigDecimal valeur, Borne borne) {
        if (valeur == null) {
            return false;
        }
        int signe = valeur.signum();
        boolean minimum = borne.zeroAdmis() ? signe >= 0 : signe > 0;
        return minimum && valeur.compareTo(borne.maximum()) <= 0 && valeur.stripTrailingZeros().scale() <= borne.decimales();
    }

    /** Forme canonique : sans zéros de fin, jamais en notation scientifique (18, et non 1.8E+1). */
    static BigDecimal canonique(BigDecimal valeur) {
        BigDecimal reduite = valeur.stripTrailingZeros();
        return reduite.scale() < 0 ? reduite.setScale(0) : reduite;
    }

    /** Bornes d'un décimal : maximum inclus, zéro admis ou non, nombre maximal de décimales. */
    record Borne(BigDecimal maximum, boolean zeroAdmis, int decimales) {
    }
}
