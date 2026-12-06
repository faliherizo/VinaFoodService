package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Quantité transférée : unité principale d'une denrée, ou portions d'un mets (ADR 0103). Au plus {@value #DECIMALES} décimales et
 * {@code 1 000 000} ; strictement positive pour un envoi, positive ou nulle pour une réception.
 */
public record Quantite(BigDecimal valeur) {

    public static final int DECIMALES = 3;
    public static final BigDecimal MAXIMUM = new BigDecimal("1000000");

    public Quantite {
        Objects.requireNonNull(valeur, "valeur");
    }

    /** Positive (ou nulle si admise), dans les bornes et à {@value #DECIMALES} décimales au plus. */
    public static boolean estValide(BigDecimal valeur, boolean nulleAdmise) {
        boolean signe = nulleAdmise ? valeur.signum() >= 0 : valeur.signum() > 0;
        return signe && valeur.compareTo(MAXIMUM) <= 0 && valeur.stripTrailingZeros().scale() <= DECIMALES;
    }
}
