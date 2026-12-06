package ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Portions d'un mets encore utilisables en surplus au site (EF-45), et s'il faut les déduire de la quantité recommandée (paramètre
 * du tenant) : sinon, elles sont seulement publiées comme facteur.
 */
public record SurplusMets(BigDecimal portions, boolean aDeduire) {

    public SurplusMets {
        Objects.requireNonNull(portions, "portions");
        if (portions.signum() < 0) {
            throw new IllegalArgumentException("Surplus négatif : " + portions);
        }
    }

    public static SurplusMets aucun() {
        return new SurplusMets(BigDecimal.ZERO, false);
    }
}
