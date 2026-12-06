package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import java.time.LocalDate;
import java.util.Objects;

/** Période de consolidation d'un exercice (EF-53) : code lisible (2026-M01, 2026-W05, 2026-B03, 2026-T1, 2026) et bornes incluses. */
public record PeriodeBudget(String code, LocalDate du, LocalDate au) {

    public PeriodeBudget {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(du, "du");
        Objects.requireNonNull(au, "au");
        if (au.isBefore(du)) {
            throw new IllegalArgumentException("période inversée");
        }
    }
}
