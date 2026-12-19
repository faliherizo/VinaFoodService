package ca.vinaitsolution.vinafoodservice.finance.application.vue;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Consommation du budget approuvé d'un site au jour, publiée aux autres modules (VF-41 ; ADR 0104, 0169) : budget annuel, budget au
 * jour, réalisé, engagé, disponible (annuel − réalisé − engagé) et écart du réalisé au budget au jour en pourcentage (absent sans
 * budget au jour). Montants au cent, dans la devise du site.
 */
public record ConsommationBudgetPublieeVue(UUID siteId, UUID budgetId, int exercice, Montants montants, Optional<BigDecimal> ecart) {

    /** Budget annuel, budget au jour, réalisé, engagé et disponible. */
    public record Montants(BigDecimal budgetAnnuel, BigDecimal budgetAuJour, BigDecimal realise, BigDecimal engage,
                           BigDecimal disponible) {

        public Montants {
            Objects.requireNonNull(budgetAnnuel, "budgetAnnuel");
            Objects.requireNonNull(budgetAuJour, "budgetAuJour");
            Objects.requireNonNull(realise, "realise");
            Objects.requireNonNull(engage, "engage");
            Objects.requireNonNull(disponible, "disponible");
        }
    }

    public ConsommationBudgetPublieeVue {
        Objects.requireNonNull(siteId, "siteId");
        Objects.requireNonNull(budgetId, "budgetId");
        Objects.requireNonNull(montants, "montants");
        Objects.requireNonNull(ecart, "ecart");
    }
}
