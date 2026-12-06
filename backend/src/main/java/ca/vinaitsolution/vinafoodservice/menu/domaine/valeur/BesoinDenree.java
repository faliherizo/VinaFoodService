package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Besoin d'une denrée sur la période, dans son unité principale (3 décimales) : quantité requise, stock théorique au site et achat
 * requis au-delà du stock.
 */
public record BesoinDenree(BigDecimal besoin, BigDecimal stock, BigDecimal achat) {

    public static final int DECIMALES = 3;

    public BesoinDenree {
        Objects.requireNonNull(besoin, "besoin");
        Objects.requireNonNull(stock, "stock");
        Objects.requireNonNull(achat, "achat");
    }

    /** Arrondi d'un besoin exact, l'achat étant ce qui dépasse le stock. */
    public static BesoinDenree de(BigDecimal besoinExact, BigDecimal stock) {
        BigDecimal achat = besoinExact.subtract(stock).max(BigDecimal.ZERO);
        return new BesoinDenree(besoinExact.setScale(DECIMALES, RoundingMode.HALF_UP), stock.setScale(DECIMALES, RoundingMode.HALF_UP),
                achat.setScale(DECIMALES, RoundingMode.HALF_UP));
    }
}
