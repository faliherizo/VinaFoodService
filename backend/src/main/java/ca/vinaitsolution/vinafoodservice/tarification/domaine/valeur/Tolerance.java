package ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.math.BigDecimal;

/** Tolérance d'un prix convenu, en pourcentage de 0 à 100, au plus deux décimales (contrôle des factures, VF-21). */
public record Tolerance(BigDecimal pourcentage) {

    static final String INVALIDE = "tarification.prix-convenu.tolerance-invalide";
    private static final BigDecimal MAXIMUM = BigDecimal.valueOf(100);

    public Tolerance {
        if (pourcentage == null || pourcentage.signum() < 0 || pourcentage.compareTo(MAXIMUM) > 0
                || pourcentage.stripTrailingZeros().scale() > 2) {
            throw ValidationEchouee.surLeChamp("tolerance", INVALIDE);
        }
        pourcentage = pourcentage.setScale(2);
    }
}
