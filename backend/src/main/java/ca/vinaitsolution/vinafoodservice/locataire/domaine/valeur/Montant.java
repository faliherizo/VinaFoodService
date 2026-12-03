package ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/** Montant en dollars canadiens, positif ou nul, au cent près (MT-10 c, ADR 0021). */
public record Montant(BigDecimal valeur) {

    public static final Montant ZERO = new Montant(BigDecimal.ZERO);
    static final String INVALIDE = "locataire.tarif.montant-invalide";
    private static final int CENTS = 2;
    private static final BigDecimal CENT_POUR_CENT = BigDecimal.valueOf(100);

    public Montant {
        Objects.requireNonNull(valeur, "valeur");
        if (valeur.signum() < 0) {
            throw new IllegalArgumentException("Montant négatif");
        }
        valeur = valeur.setScale(CENTS, RoundingMode.HALF_UP);
    }

    /** Montant saisi : absent, négatif ou au-delà du cent, refusé sur le champ désigné. */
    public static Montant saisi(BigDecimal valeur, String champ) {
        if (valeur == null || valeur.signum() < 0 || valeur.stripTrailingZeros().scale() > CENTS) {
            throw ValidationEchouee.surLeChamp(champ, INVALIDE);
        }
        return new Montant(valeur);
    }

    public Montant plus(Montant autre) {
        return new Montant(valeur.add(autre.valeur));
    }

    public Montant fois(long quantite) {
        return new Montant(valeur.multiply(BigDecimal.valueOf(quantite)));
    }

    /** Part de ce montant au taux donné, arrondie au cent (demi supérieur). */
    public Montant auTaux(Taux taux) {
        return new Montant(valeur.multiply(taux.pourcentage()).divide(CENT_POUR_CENT, CENTS, RoundingMode.HALF_UP));
    }
}
