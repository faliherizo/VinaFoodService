package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Montants d'un budget mois par mois (EF-51, EF-52) : douze montants de 0 à {@value #MAXIMUM_TEXTE} $, au cent. Le budget d'une
 * période quelconque se répartit au prorata des jours de chaque mois qu'elle recouvre ; le budget annuel est leur somme.
 */
public record RepartitionBudget(List<BigDecimal> mois) {

    public static final String MONTANTS_INVALIDES = "finance.budget.montants-invalides";
    public static final String MONTANT_INVALIDE = "finance.budget.montant-invalide";
    public static final String MOIS_HORS_PERIODE = "finance.budget.mois-hors-periode";
    public static final int MOIS = 12;
    static final String MAXIMUM_TEXTE = "100 000 000";
    private static final BigDecimal MAXIMUM = new BigDecimal("100000000");
    private static final int DECIMALES = 2;

    public RepartitionBudget {
        List<ErreurChamp> erreurs = verifier(mois.stream().map(Optional::ofNullable).toList());
        if (!erreurs.isEmpty()) {
            throw new ValidationEchouee(erreurs);
        }
        mois = mois.stream().map(montant -> montant.setScale(DECIMALES, RoundingMode.UNNECESSARY)).toList();
    }

    /** Toutes les erreurs d'une saisie : douze montants exigés, chacun de 0 à 100 000 000 $, au cent. */
    public static List<ErreurChamp> verifier(List<Optional<BigDecimal>> saisis) {
        if (saisis.size() != MOIS) {
            return List.of(new ErreurChamp("montants", MONTANTS_INVALIDES));
        }
        List<ErreurChamp> erreurs = new ArrayList<>();
        for (int rang = 0; rang < MOIS; rang++) {
            if (!estValide(saisis.get(rang))) {
                erreurs.add(new ErreurChamp("montants[" + rang + "]", MONTANT_INVALIDE));
            }
        }
        return erreurs;
    }

    /** @throws ValidationEchouee sur {@code montants} ou {@code montants[i]}, toutes ensemble */
    public static RepartitionBudget lire(List<Optional<BigDecimal>> saisis) {
        List<ErreurChamp> erreurs = verifier(saisis);
        if (!erreurs.isEmpty()) {
            throw new ValidationEchouee(erreurs);
        }
        return new RepartitionBudget(saisis.stream().map(Optional::orElseThrow).toList());
    }

    private static boolean estValide(Optional<BigDecimal> montant) {
        return montant.filter(valeur -> valeur.signum() >= 0 && valeur.compareTo(MAXIMUM) <= 0 && valeur.stripTrailingZeros().scale() <= DECIMALES)
                .isPresent();
    }

    public BigDecimal annuel() {
        return mois.stream().reduce(BigDecimal.ZERO.setScale(DECIMALES), BigDecimal::add);
    }

    /** Budget des jours de {@code du} à {@code au} inclus de l'exercice : chaque mois au prorata de ses jours recouverts, au cent. */
    public BigDecimal pour(Exercice exercice, LocalDate du, LocalDate au) {
        return pour(exercice, PeriodeService.exercice(exercice), du, au);
    }

    /**
     * Budget des jours de {@code du} à {@code au} inclus, mesuré sur la période de service (ADR 0173) : le montant d'un mois se répartit
     * sur les seuls jours de ce mois couverts par la période, et seuls ces jours-là comptent.
     */
    public BigDecimal pour(Exercice exercice, PeriodeService periode, LocalDate du, LocalDate au) {
        BigDecimal somme = BigDecimal.ZERO;
        Optional<PeriodeService> mesuree = periode.inter(du, au);
        for (int rang = 0; rang < MOIS && mesuree.isPresent(); rang++) {
            YearMonth mois = YearMonth.of(exercice.annee(), rang + 1);
            long servis = periode.joursDans(mois);
            long recouverts = mesuree.get().joursDans(mois);
            if (recouverts > 0) {
                somme = somme.add(this.mois.get(rang).multiply(BigDecimal.valueOf(recouverts))
                        .divide(BigDecimal.valueOf(servis), MathContext.DECIMAL64));
            }
        }
        return somme.setScale(DECIMALES, RoundingMode.HALF_UP);
    }

    /** Un mois que la période de service ne touche pas doit valoir 0 : une erreur par mois fautif (ADR 0173). */
    public List<ErreurChamp> horsPeriode(Exercice exercice, PeriodeService periode) {
        List<ErreurChamp> erreurs = new ArrayList<>();
        for (int rang = 0; rang < MOIS; rang++) {
            if (mois.get(rang).signum() != 0 && periode.joursDans(YearMonth.of(exercice.annee(), rang + 1)) == 0) {
                erreurs.add(new ErreurChamp("montants[" + rang + "]", MOIS_HORS_PERIODE));
            }
        }
        return erreurs;
    }
}
