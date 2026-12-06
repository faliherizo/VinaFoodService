package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Tolérance d'écart du contrôle des prix facturés, donnée du tenant (ADR 0005) : un pourcentage du prix convenu (0 à 100, deux
 * décimales) et un montant (0 à 100 000 $, au cent). Un écart qui tient dans l'un ou l'autre est « sous le seuil ».
 */
public record ToleranceEcart(BigDecimal pourcentage, BigDecimal montant) {

    public static final String INVALIDE = "finance.controle.tolerance-invalide";
    static final BigDecimal POURCENTAGE_MAX = BigDecimal.valueOf(100);
    static final BigDecimal MONTANT_MAX = BigDecimal.valueOf(100_000);
    public static final ToleranceEcart AUCUNE = new ToleranceEcart(BigDecimal.ZERO, BigDecimal.ZERO);

    /** @throws ValidationEchouee sur {@code tolerancePourcentage} et {@code toleranceMontant}, ensemble */
    public ToleranceEcart {
        List<ErreurChamp> erreurs = new ArrayList<>();
        if (!estDansLesBornes(pourcentage, POURCENTAGE_MAX)) {
            erreurs.add(new ErreurChamp("tolerancePourcentage", INVALIDE));
        }
        if (!estDansLesBornes(montant, MONTANT_MAX)) {
            erreurs.add(new ErreurChamp("toleranceMontant", INVALIDE));
        }
        if (!erreurs.isEmpty()) {
            throw new ValidationEchouee(erreurs);
        }
        pourcentage = pourcentage.setScale(Valorisation.DECIMALES_MONTANT);
        montant = montant.setScale(Valorisation.DECIMALES_MONTANT);
    }

    private static boolean estDansLesBornes(BigDecimal valeur, BigDecimal maximum) {
        return valeur != null && valeur.signum() >= 0 && valeur.compareTo(maximum) <= 0
                && valeur.stripTrailingZeros().scale() <= Valorisation.DECIMALES_MONTANT;
    }
}
