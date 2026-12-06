package ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.Period;
import java.time.temporal.TemporalAdjusters;
import java.util.function.UnaryOperator;

/**
 * Périodicités des rapports (EF-13) : invariants du calendrier, pas des données du tenant (ADR 0128). La semaine commence le lundi
 * (ISO 8601) ; le trimestre est civil.
 */
public enum Periodicite {
    QUOTIDIENNE(Period.ofDays(1), jour -> jour),
    HEBDOMADAIRE(Period.ofWeeks(1), jour -> jour.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))),
    MENSUELLE(Period.ofMonths(1), jour -> jour.withDayOfMonth(1)),
    TRIMESTRIELLE(Period.ofMonths(3), jour -> jour.withDayOfMonth(1).withMonth((jour.getMonthValue() - 1) / 3 * 3 + 1)),
    ANNUELLE(Period.ofYears(1), jour -> jour.withDayOfYear(1));

    private final Period pas;
    private final UnaryOperator<LocalDate> debut;

    Periodicite(Period pas, UnaryOperator<LocalDate> debut) {
        this.pas = pas;
        this.debut = debut;
    }

    /** La période qui contient ce jour. */
    public Periode periode(LocalDate jour) {
        LocalDate premier = debut.apply(jour);
        return new Periode(premier, premier.plus(pas).minusDays(1));
    }

    /** La période décalée de {@code nombre} pas (négatif : vers le passé). */
    public Periode decaler(Periode periode, int nombre) {
        return periode(periode.debut().plus(pas.multipliedBy(nombre)));
    }
}
