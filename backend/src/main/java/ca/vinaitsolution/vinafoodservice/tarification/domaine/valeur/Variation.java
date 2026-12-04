package ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/** Variation d'un prix par rapport au prix en vigueur, en pourcentage signé à une décimale (« +27,3 % »). */
public record Variation(BigDecimal pourcentage) {

    private static final BigDecimal CENT = BigDecimal.valueOf(100);

    public Variation {
        Objects.requireNonNull(pourcentage, "pourcentage");
        pourcentage = pourcentage.setScale(1, RoundingMode.HALF_UP);
    }

    /** (nouveau − ancien) / ancien, en pourcentage arrondi au dixième. */
    public static Variation entre(Montant ancien, Montant nouveau) {
        return new Variation(nouveau.valeur().subtract(ancien.valeur()).multiply(CENT)
                .divide(ancien.valeur(), 1, RoundingMode.HALF_UP));
    }

    /** Vrai si la valeur absolue de la variation dépasse strictement le seuil. */
    public boolean depasse(SeuilVariation seuil) {
        return pourcentage.abs().compareTo(BigDecimal.valueOf(seuil.pourcentage())) > 0;
    }
}
