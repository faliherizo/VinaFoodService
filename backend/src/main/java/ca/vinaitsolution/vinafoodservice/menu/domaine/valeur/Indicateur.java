package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Indicateur d'une simulation (VF-20, EF-28) : couverts servis, portions, coût total et par couvert, valeur des achats requis au-delà
 * du stock, pertes attendues en portions et en valeur. Chacun s'arrondit une seule fois, à sa précision publiée.
 */
public enum Indicateur {
    COUVERTS(0, false),
    PORTIONS(1, false),
    COUT_TOTAL(2, true),
    COUT_PAR_COUVERT(2, true),
    ACHATS_VALEUR(2, true),
    PERTES_PORTIONS(1, false),
    PERTES_VALEUR(2, true);

    private final int decimales;
    private final boolean monetaire;

    Indicateur(int decimales, boolean monetaire) {
        this.decimales = decimales;
        this.monetaire = monetaire;
    }

    /** Un montant : visible seulement avec la permission de lire les coûts du site. */
    public boolean estMonetaire() {
        return monetaire;
    }

    public BigDecimal arrondir(BigDecimal valeur) {
        return valeur.setScale(decimales, RoundingMode.HALF_UP);
    }
}
