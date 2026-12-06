package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Ligne d'une facture fournisseur : la denrée de la commande (nom retenu à la saisie), la quantité facturée en unités de commande
 * (comme la commande et la réception) et le prix unitaire facturé (ADR 0103).
 */
public record LigneFacture(DenreeId denree, String designation, BigDecimal quantite, BigDecimal prix) {

    public static final BigDecimal QUANTITE_MAX = new BigDecimal("99999");
    public static final BigDecimal PRIX_MAX = new BigDecimal("1000000");
    public static final int DECIMALES_QUANTITE = 3;
    public static final int DECIMALES_PRIX = 4;

    public LigneFacture {
        Objects.requireNonNull(denree, "denree");
        Objects.requireNonNull(designation, "designation");
        Objects.requireNonNull(quantite, "quantite");
        Objects.requireNonNull(prix, "prix");
    }

    /** Strictement positive, au plus {@code 99 999} et {@value #DECIMALES_QUANTITE} décimales. */
    public static boolean estQuantiteValide(BigDecimal quantite) {
        return quantite != null && quantite.signum() > 0 && quantite.compareTo(QUANTITE_MAX) <= 0
                && quantite.stripTrailingZeros().scale() <= DECIMALES_QUANTITE;
    }

    /** Strictement positif, au plus {@code 1 000 000} et {@value #DECIMALES_PRIX} décimales. */
    public static boolean estPrixValide(BigDecimal prix) {
        return prix != null && prix.signum() > 0 && prix.compareTo(PRIX_MAX) <= 0 && prix.stripTrailingZeros().scale() <= DECIMALES_PRIX;
    }

    /** Quantité × prix facturés, au cent. */
    public BigDecimal montant() {
        return quantite.multiply(prix).setScale(Valorisation.DECIMALES_MONTANT, RoundingMode.HALF_UP);
    }
}
