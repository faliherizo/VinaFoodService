package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Seuils d'alerte de la consommation des budgets, donnée du tenant (ADR 0005) : un écart du réalisé au budget du jour, en pourcentage,
 * au-delà duquel le site est en avertissement, puis critique. De 0 à 100 %, au centième ; le critique n'est jamais sous l'avertissement.
 */
public record SeuilsBudget(BigDecimal avertissement, BigDecimal critique) {

    public static final String INVALIDE = "finance.budget.seuil-invalide";
    private static final BigDecimal CENT = new BigDecimal("100");
    // Déclaré après CENT : l'initialisation statique suit l'ordre du texte.
    public static final SeuilsBudget PAR_DEFAUT = new SeuilsBudget(new BigDecimal("5.00"), new BigDecimal("10.00"));
    private static final int DECIMALES = 2;

    public SeuilsBudget {
        List<ErreurChamp> erreurs = verifier(Optional.ofNullable(avertissement), Optional.ofNullable(critique));
        if (!erreurs.isEmpty()) {
            throw new ValidationEchouee(erreurs);
        }
        avertissement = avertissement.setScale(DECIMALES);
        critique = critique.setScale(DECIMALES);
    }

    private static List<ErreurChamp> verifier(Optional<BigDecimal> avertissement, Optional<BigDecimal> critique) {
        List<ErreurChamp> erreurs = new ArrayList<>();
        if (!estValide(avertissement)) {
            erreurs.add(new ErreurChamp("seuilAvertissement", INVALIDE));
        }
        if (!estValide(critique) || avertissement.isPresent() && critique.get().compareTo(avertissement.get()) < 0) {
            erreurs.add(new ErreurChamp("seuilCritique", INVALIDE));
        }
        return erreurs;
    }

    private static boolean estValide(Optional<BigDecimal> seuil) {
        return seuil.filter(valeur -> valeur.signum() >= 0 && valeur.compareTo(CENT) <= 0 && valeur.stripTrailingZeros().scale() <= DECIMALES)
                .isPresent();
    }

    /** Statut d'un écart en pourcentage (positif : dépassement) ; sans écart calculable, conforme. */
    public StatutBudget statut(Optional<BigDecimal> ecart) {
        if (ecart.isEmpty() || ecart.get().compareTo(avertissement) < 0) {
            return StatutBudget.CONFORME;
        }
        return ecart.get().compareTo(critique) >= 0 ? StatutBudget.CRITIQUE : StatutBudget.AVERTISSEMENT;
    }
}
