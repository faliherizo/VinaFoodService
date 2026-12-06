package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Fréquence de consolidation de l'information financière (EF-53) : stratégie qui découpe un exercice en périodes, bornées à l'exercice.
 * Bimensuelle : deux périodes par mois (du 1er au 15, du 16 à la fin). « Par quart » ne s'applique pas aux écritures, datées au jour.
 */
public enum Frequence {
    HEBDOMADAIRE {
        @Override
        List<PeriodeBudget> decouper(Exercice exercice) {
            List<PeriodeBudget> periodes = new ArrayList<>();
            SemaineIso semaine = SemaineIso.de(exercice.du());
            while (!semaine.du().isAfter(exercice.au())) {
                periodes.add(borner(semaine.toString(), semaine.du(), semaine.au(), exercice));
                semaine = SemaineIso.de(semaine.du().plusWeeks(1));
            }
            return periodes;
        }
    },
    BIMENSUELLE {
        @Override
        List<PeriodeBudget> decouper(Exercice exercice) {
            List<PeriodeBudget> periodes = new ArrayList<>();
            for (int mois = 1; mois <= MOIS; mois++) {
                LocalDate debut = LocalDate.of(exercice.annee(), mois, 1);
                periodes.add(new PeriodeBudget(code(exercice, "B", 2 * mois - 1), debut, debut.withDayOfMonth(MILIEU)));
                periodes.add(new PeriodeBudget(code(exercice, "B", 2 * mois), debut.withDayOfMonth(MILIEU + 1),
                        debut.with(TemporalAdjusters.lastDayOfMonth())));
            }
            return periodes;
        }
    },
    MENSUELLE {
        @Override
        List<PeriodeBudget> decouper(Exercice exercice) {
            List<PeriodeBudget> periodes = new ArrayList<>();
            for (int mois = 1; mois <= MOIS; mois++) {
                LocalDate debut = LocalDate.of(exercice.annee(), mois, 1);
                periodes.add(new PeriodeBudget(code(exercice, "M", mois), debut, debut.with(TemporalAdjusters.lastDayOfMonth())));
            }
            return periodes;
        }
    },
    TRIMESTRIELLE {
        @Override
        List<PeriodeBudget> decouper(Exercice exercice) {
            List<PeriodeBudget> periodes = new ArrayList<>();
            for (int trimestre = 1; trimestre <= TRIMESTRES; trimestre++) {
                LocalDate debut = LocalDate.of(exercice.annee(), 3 * trimestre - 2, 1);
                periodes.add(new PeriodeBudget(exercice.annee() + "-T" + trimestre, debut,
                        debut.plusMonths(2).with(TemporalAdjusters.lastDayOfMonth())));
            }
            return periodes;
        }
    },
    ANNUELLE {
        @Override
        List<PeriodeBudget> decouper(Exercice exercice) {
            return List.of(new PeriodeBudget(String.valueOf(exercice.annee()), exercice.du(), exercice.au()));
        }
    };

    public static final String INVALIDE = "finance.budget.frequence-invalide";
    private static final int MOIS = 12;
    private static final int MILIEU = 15;
    private static final int TRIMESTRES = 4;

    abstract List<PeriodeBudget> decouper(Exercice exercice);

    /** Périodes de l'exercice, dans l'ordre, sans chevauchement, qui le couvrent exactement. */
    public List<PeriodeBudget> periodes(Exercice exercice) {
        return List.copyOf(decouper(exercice));
    }

    /** @throws ValidationEchouee sur {@code frequence} pour un code inconnu */
    public static Frequence lire(String code) {
        try {
            return valueOf(code.strip().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException | NullPointerException inconnue) {
            throw ValidationEchouee.surLeChamp("frequence", INVALIDE);
        }
    }

    private static String code(Exercice exercice, String prefixe, int rang) {
        return String.format("%d-%s%02d", exercice.annee(), prefixe, rang);
    }

    private static PeriodeBudget borner(String code, LocalDate du, LocalDate au, Exercice exercice) {
        LocalDate debut = du.isBefore(exercice.du()) ? exercice.du() : du;
        LocalDate fin = au.isAfter(exercice.au()) ? exercice.au() : au;
        return new PeriodeBudget(code, debut, fin);
    }
}
