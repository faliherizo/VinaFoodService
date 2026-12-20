package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.Optional;

/**
 * Période de service d'un prestataire sur un site pendant un exercice (VF-45, EF-51 ; ADR 0173) : bornes incluses, dans l'exercice. Un
 * budget n'est mesuré que sur sa période ; deux budgets d'un même site et exercice ne se chevauchent pas.
 */
public record PeriodeService(LocalDate du, LocalDate au) {

    public static final String PERIODE_INVALIDE = "finance.budget.periode-invalide";
    public static final String PERIODES_CHEVAUCHANTES = "finance.budget.periodes-chevauchantes";

    public PeriodeService {
        Objects.requireNonNull(du, "du");
        Objects.requireNonNull(au, "au");
        if (au.isBefore(du)) {
            throw new IllegalArgumentException("période inversée");
        }
    }

    /** L'exercice entier : la période d'un budget saisi sans période (et de tout budget antérieur à VF-45). */
    public static PeriodeService exercice(Exercice exercice) {
        return new PeriodeService(exercice.du(), exercice.au());
    }

    /**
     * Période saisie, bornes incluses dans l'exercice.
     *
     * @throws ValidationEchouee sur {@code du} si elle est inversée ou déborde de l'exercice
     */
    public static PeriodeService dans(Exercice exercice, LocalDate du, LocalDate au) {
        if (au.isBefore(du) || !exercice.contient(du) || !exercice.contient(au)) {
            throw ValidationEchouee.surLeChamp("du", PERIODE_INVALIDE);
        }
        return new PeriodeService(du, au);
    }

    /** Partie commune avec l'intervalle {@code [debut, fin]} ; vide s'ils sont disjoints. */
    public Optional<PeriodeService> inter(LocalDate debut, LocalDate fin) {
        LocalDate bas = debut.isAfter(du) ? debut : du;
        LocalDate haut = fin.isBefore(au) ? fin : au;
        return haut.isBefore(bas) ? Optional.empty() : Optional.of(new PeriodeService(bas, haut));
    }

    public boolean chevauche(PeriodeService autre) {
        return !autre.au.isBefore(du) && !autre.du.isAfter(au);
    }

    public boolean contient(LocalDate jour) {
        return !jour.isBefore(du) && !jour.isAfter(au);
    }

    /** Jours de ce mois couverts par la période (0 si elle ne le touche pas). */
    public long joursDans(YearMonth mois) {
        return inter(mois.atDay(1), mois.atEndOfMonth()).map(PeriodeService::jours).orElse(0L);
    }

    public long jours() {
        return ChronoUnit.DAYS.between(du, au) + 1;
    }
}
