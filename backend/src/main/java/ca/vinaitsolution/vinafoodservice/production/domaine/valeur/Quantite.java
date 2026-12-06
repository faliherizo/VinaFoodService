package ca.vinaitsolution.vinafoodservice.production.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Quantité produite, servie, laissée en surplus ou perdue (ADR 0103) : décimale de 0 à 100 000, au plus 3 décimales, jamais un
 * flottant. Son unité est portée par l'objet qui la contient : des portions pour un mets, l'unité principale pour une denrée.
 */
public record Quantite(BigDecimal valeur) {

    static final BigDecimal MAXIMUM = new BigDecimal("100000");
    static final int DECIMALES = 3;

    public Quantite {
        Objects.requireNonNull(valeur, "valeur");
        if (!estAdmise(valeur)) {
            throw new IllegalArgumentException("Quantité hors bornes");
        }
        valeur = valeur.stripTrailingZeros();
        if (valeur.scale() < 0) {
            valeur = valeur.setScale(0);
        }
    }

    /**
     * Lit une quantité saisie.
     *
     * @param positive vrai si zéro est refusé
     * @throws ValidationEchouee sur {@code champ}, avec {@code code}, si la saisie est absente ou hors bornes
     */
    public static Quantite lire(BigDecimal saisie, boolean positive, String champ, String code) {
        if (saisie == null || !estAdmise(saisie) || positive && saisie.signum() == 0) {
            throw ValidationEchouee.surLeChamp(champ, code);
        }
        return new Quantite(saisie);
    }

    public boolean estNulle() {
        return valeur.signum() == 0;
    }

    public boolean depasse(Quantite autre) {
        return valeur.compareTo(autre.valeur) > 0;
    }

    public Quantite plus(Quantite autre) {
        return new Quantite(valeur.add(autre.valeur).min(MAXIMUM));
    }

    private static boolean estAdmise(BigDecimal saisie) {
        return saisie.signum() >= 0 && saisie.compareTo(MAXIMUM) <= 0 && saisie.stripTrailingZeros().scale() <= DECIMALES;
    }
}
