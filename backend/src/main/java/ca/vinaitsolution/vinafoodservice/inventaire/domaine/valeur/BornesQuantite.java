package ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur;

import java.math.BigDecimal;
import java.util.Optional;

/** Bornes d'une quantité d'inventaire : au plus 3 décimales et 1 000 000 en valeur absolue. */
public final class BornesQuantite {

    public static final BigDecimal MAXIMUM = new BigDecimal("1000000");
    public static final int DECIMALES = 3;
    public static final String QUANTITE_INVALIDE = "inventaire.quantite.invalide";

    private BornesQuantite() {
    }

    /** Un ajustement : présent, non nul, dans les bornes. */
    public static boolean estAjustement(Optional<BigDecimal> quantite) {
        return quantite.filter(BornesQuantite::dansLesBornes).filter(valeur -> valeur.signum() != 0).isPresent();
    }

    /** Une quantité entrée, inscrite en lot ou congelée : présente, positive, dans les bornes. */
    public static boolean estPositive(Optional<BigDecimal> quantite) {
        return quantite.filter(BornesQuantite::dansLesBornes).filter(valeur -> valeur.signum() > 0).isPresent();
    }

    /** Un comptage : présent, positif ou nul, dans les bornes. */
    public static boolean estComptage(Optional<BigDecimal> quantite) {
        return quantite.filter(BornesQuantite::dansLesBornes).filter(valeur -> valeur.signum() >= 0).isPresent();
    }

    public static boolean dansLesBornes(BigDecimal quantite) {
        return quantite.stripTrailingZeros().scale() <= DECIMALES && quantite.abs().compareTo(MAXIMUM) <= 0;
    }
}
