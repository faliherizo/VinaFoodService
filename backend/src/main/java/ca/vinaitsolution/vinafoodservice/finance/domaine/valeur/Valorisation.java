package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Coût unitaire retenu pour une ligne et sa valeur au cent : coût moyen pondéré de la sortie d'inventaire (ADR 0124) ou coût de
 * revient par portion (ADR 0135). Figée à l'expédition.
 */
public record Valorisation(BigDecimal coutUnitaire, BigDecimal valeur) {

    public static final int DECIMALES_MONTANT = 2;

    public Valorisation {
        Objects.requireNonNull(coutUnitaire, "coutUnitaire");
        Objects.requireNonNull(valeur, "valeur");
        valeur = valeur.setScale(DECIMALES_MONTANT, RoundingMode.HALF_UP);
    }

    /** Quantité × coût unitaire, arrondie au cent. */
    public static Valorisation de(BigDecimal quantite, BigDecimal coutUnitaire) {
        return new Valorisation(coutUnitaire, quantite.multiply(coutUnitaire));
    }

    /** Valeur d'une autre quantité au même coût unitaire, au cent. */
    public BigDecimal valeurDe(BigDecimal quantite) {
        return quantite.multiply(coutUnitaire).setScale(DECIMALES_MONTANT, RoundingMode.HALF_UP);
    }
}
