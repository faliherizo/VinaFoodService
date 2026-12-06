package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Quantité constatée à la réception, en unités de commande de l'article (comme la commande) : de 0 à {@value #MAXIMUM}, au plus 3
 * décimales. Le champ fautif est nommé par la fabrique : quantité livrée ou retournée.
 */
public record QuantiteRecue(BigDecimal valeur) {

    public static final int MAXIMUM = 99_999;
    public static final String INVALIDE = "approvisionnement.reception.quantite-invalide";
    private static final int DECIMALES = 3;

    public QuantiteRecue {
        Objects.requireNonNull(valeur, "valeur");
        if (!estValide(valeur)) {
            throw new IllegalArgumentException("Quantité reçue hors bornes");
        }
    }

    /** @throws ValidationEchouee sur {@code quantiteLivree} si elle manque ou sort des bornes */
    public static QuantiteRecue livree(BigDecimal valeur) {
        return sur("quantiteLivree", valeur);
    }

    /** Une quantité retournée est strictement positive. */
    public static QuantiteRecue retournee(BigDecimal valeur) {
        if (valeur != null && valeur.signum() == 0) {
            throw ValidationEchouee.surLeChamp("quantiteRetournee", INVALIDE);
        }
        return sur("quantiteRetournee", valeur);
    }

    private static QuantiteRecue sur(String champ, BigDecimal valeur) {
        if (valeur == null || !estValide(valeur)) {
            throw ValidationEchouee.surLeChamp(champ, INVALIDE);
        }
        return new QuantiteRecue(valeur);
    }

    private static boolean estValide(BigDecimal valeur) {
        return valeur.signum() >= 0 && valeur.compareTo(BigDecimal.valueOf(MAXIMUM)) <= 0 && valeur.stripTrailingZeros().scale() <= DECIMALES;
    }

    public BigDecimal moins(QuantiteRecue autre) {
        return valeur.subtract(autre.valeur);
    }
}
