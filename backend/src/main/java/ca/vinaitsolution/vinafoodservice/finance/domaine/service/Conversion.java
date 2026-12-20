package ca.vinaitsolution.vinafoodservice.finance.domaine.service;

import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.LigneFacture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.TauxApplique;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Valorisation;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Conversion d'une pièce dans la devise de tenue (EF-43, EF-51 ; ADR 0172), au taux en vigueur à sa date
 * ({@code TauxChange.enVigueur}). Un montant converti est arrondi au cent, demi vers le haut ; une facture se convertit ligne par
 * ligne, puis les lignes converties s'additionnent, pour que le total converti égale la somme des lignes affichées.
 */
public final class Conversion {

    /** Décimales d'un prix unitaire converti (celles d'un prix facturé). */
    public static final int DECIMALES_PRIX = LigneFacture.DECIMALES_PRIX;

    private Conversion() {
    }

    /** Montant × taux, au cent, demi vers le haut. */
    public static BigDecimal montant(BigDecimal montant, TauxApplique taux) {
        return montant.multiply(taux.taux()).setScale(Valorisation.DECIMALES_MONTANT, RoundingMode.HALF_UP);
    }

    /** Prix unitaire × taux, au dix-millième, demi vers le haut. */
    public static BigDecimal prix(BigDecimal prix, TauxApplique taux) {
        return prix.multiply(taux.taux()).setScale(DECIMALES_PRIX, RoundingMode.HALF_UP);
    }

    /** Somme des montants convertis un à un. */
    public static BigDecimal total(List<BigDecimal> montants, TauxApplique taux) {
        return montants.stream().map(montant -> montant(montant, taux))
                .reduce(BigDecimal.ZERO.setScale(Valorisation.DECIMALES_MONTANT), BigDecimal::add);
    }

    /** La ligne au prix unitaire converti, pour la comparer au prix convenu. */
    public static LigneFacture ligne(LigneFacture ligne, TauxApplique taux) {
        if (!taux.estConversion()) {
            return ligne;
        }
        return new LigneFacture(ligne.denree(), ligne.designation(), ligne.quantite(), prix(ligne.prix(), taux));
    }
}
