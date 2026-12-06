package ca.vinaitsolution.vinafoodservice.production.domaine.valeur;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Valeur d'une perte au moment de son écriture, en dollars au cent (ADR 0103 : arrondi à la présentation) ; partielle quand le
 * coût du mets ne couvre pas tous ses ingrédients — c'est alors un minimum, jamais un coût compté à 0 $ (ADR 0116).
 */
public record Valorisation(BigDecimal montant, boolean estPartielle) {

    public Valorisation {
        Objects.requireNonNull(montant, "montant");
        if (montant.signum() < 0) {
            throw new IllegalArgumentException("Montant négatif");
        }
        montant = montant.setScale(2, RoundingMode.HALF_UP);
    }

    /** Coût par portion × portions perdues. */
    public static Valorisation dePortions(BigDecimal coutParPortion, Quantite portions, boolean estPartielle) {
        return new Valorisation(coutParPortion.multiply(portions.valeur()), estPartielle);
    }
}
