package ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Montant forfaitaire par personne qu'un type de service de traiteur ajoute au coût de revient d'un service servi (ADR 0176) :
 * donnée du tenant, de 0 à {@value #MAXIMUM_TEXTE} $ au cent, dans la devise de tenue (ADR 0172).
 */
public record ForfaitParPersonne(TypeTraiteurId type, BigDecimal montant) {

    static final String MAXIMUM_TEXTE = "1000";
    public static final BigDecimal MAXIMUM = new BigDecimal(MAXIMUM_TEXTE);
    public static final String INVALIDE = "traiteur.imputation.forfait-invalide";
    private static final int DECIMALES = 2;

    public ForfaitParPersonne {
        Objects.requireNonNull(type, "type");
        if (!estAdmis(montant)) {
            throw new IllegalArgumentException("Forfait par personne hors bornes");
        }
        montant = montant.setScale(DECIMALES, RoundingMode.UNNECESSARY);
    }

    /** Montant présent, de 0 au maximum, d'au plus deux décimales. */
    public static boolean estAdmis(BigDecimal montant) {
        return montant != null && montant.signum() >= 0 && montant.compareTo(MAXIMUM) <= 0
                && montant.stripTrailingZeros().scale() <= DECIMALES;
    }
}
