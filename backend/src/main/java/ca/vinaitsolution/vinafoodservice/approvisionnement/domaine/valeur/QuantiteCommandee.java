package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.math.BigDecimal;

/** Quantité commandée en unités de commande de l'article : de 0 à {@value #MAXIMUM}, au plus 3 décimales. */
public record QuantiteCommandee(BigDecimal valeur) {

    public static final int MAXIMUM = 99_999;
    public static final String INVALIDE = "approvisionnement.commande.quantite-invalide";
    public static final QuantiteCommandee AUCUNE = new QuantiteCommandee(BigDecimal.ZERO);
    private static final int DECIMALES = 3;

    public QuantiteCommandee {
        if (valeur == null || valeur.signum() < 0 || valeur.compareTo(BigDecimal.valueOf(MAXIMUM)) > 0
                || valeur.stripTrailingZeros().scale() > DECIMALES) {
            throw ValidationEchouee.surLeChamp("quantite", INVALIDE);
        }
    }

    public boolean estNulle() {
        return valeur.signum() == 0;
    }
}
