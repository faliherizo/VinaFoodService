package ca.vinaitsolution.vinafoodservice.recette.domaine.valeur;

import java.math.BigDecimal;

/** Règle partagée des décimaux du bottin (ADR 0103) : jamais de flottant ; bornes incluses et nombre maximal de décimales. */
final class Decimaux {

    private Decimaux() {
    }

    static boolean estAdmis(BigDecimal valeur, Borne borne) {
        return valeur != null && valeur.compareTo(borne.minimum()) >= 0 && valeur.compareTo(borne.maximum()) <= 0
                && valeur.stripTrailingZeros().scale() <= borne.decimales();
    }

    /** Forme canonique : sans zéros de fin, jamais en notation scientifique. */
    static BigDecimal canonique(BigDecimal valeur) {
        BigDecimal reduite = valeur.stripTrailingZeros();
        return reduite.scale() < 0 ? reduite.setScale(0) : reduite;
    }

    /** Bornes d'un décimal : minimum et maximum inclus, nombre maximal de décimales. */
    record Borne(BigDecimal minimum, BigDecimal maximum, int decimales) {
    }
}
