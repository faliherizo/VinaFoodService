package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Montant prévisionnel exact (jamais arrondi avant d'être rendu, ADR 0121) ; partiel : un minimum, un mets au moins n'étant pas
 * chiffré ou ne l'étant qu'en partie (jamais compté à 0 $ sans le dire).
 */
public record MontantPrevu(BigDecimal exact, boolean estPartiel) {

    public static final MontantPrevu NUL = new MontantPrevu(BigDecimal.ZERO, false);
    static final int CENTS = 2;

    public MontantPrevu {
        Objects.requireNonNull(exact, "exact");
    }

    public MontantPrevu plus(MontantPrevu autre) {
        return new MontantPrevu(exact.add(autre.exact), estPartiel || autre.estPartiel);
    }

    /** Montant rendu, au cent (demi supérieur), une seule fois. */
    public BigDecimal arrondi() {
        return exact.setScale(CENTS, RoundingMode.HALF_UP);
    }
}
