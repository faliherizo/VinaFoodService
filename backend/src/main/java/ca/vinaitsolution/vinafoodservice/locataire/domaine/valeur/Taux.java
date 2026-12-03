package ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.math.BigDecimal;
import java.util.Objects;

/** Taux de taxe en pour cent, de 0 à 100, au millième près (ex. 9,975). */
public record Taux(BigDecimal pourcentage) {

    static final String INVALIDE = "locataire.taxe.taux-invalide";
    private static final int DECIMALES = 3;
    private static final BigDecimal MAXIMUM = BigDecimal.valueOf(100);

    public Taux {
        Objects.requireNonNull(pourcentage, "pourcentage");
        if (pourcentage.signum() < 0 || pourcentage.compareTo(MAXIMUM) > 0 || pourcentage.stripTrailingZeros().scale() > DECIMALES) {
            throw ValidationEchouee.surLeChamp("taux", INVALIDE);
        }
        pourcentage = pourcentage.setScale(DECIMALES);
    }

    /** Taux saisi ; absent, refusé sur le champ {@code taux}. */
    public static Taux saisi(BigDecimal pourcentage) {
        if (pourcentage == null) {
            throw ValidationEchouee.surLeChamp("taux", INVALIDE);
        }
        return new Taux(pourcentage);
    }
}
