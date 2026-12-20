package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/** Montants approuvés d'un budget et sa période de service (VF-45 ; ADR 0173) : ce que mesure la consommation d'un site. */
public record MontantsServis(RepartitionBudget montants, PeriodeService periode) {

    public MontantsServis {
        Objects.requireNonNull(montants, "montants");
        Objects.requireNonNull(periode, "periode");
    }

    public BigDecimal annuel() {
        return montants.annuel();
    }

    /** Budget des jours de {@code du} à {@code au} inclus que couvre la période de service. */
    public BigDecimal pour(Exercice exercice, LocalDate du, LocalDate au) {
        return montants.pour(exercice, periode, du, au);
    }
}
