package ca.vinaitsolution.vinafoodservice.pilotage.application.vue;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Consommation du budget approuvé d'un site au jour, vue par le pilotage (VF-41) : exercice, budget annuel, budget au jour, réalisé,
 * engagé, disponible et écart du réalisé au budget au jour en pourcentage (absent sans budget au jour).
 */
public record BudgetSitePilotageVue(UUID siteId, UUID budgetId, int exercice, Montants montants, Optional<BigDecimal> ecart) {

    /** Montants au cent, dans la devise du site. */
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

    public BudgetSitePilotageVue {
        Objects.requireNonNull(siteId, "siteId");
        Objects.requireNonNull(budgetId, "budgetId");
        Objects.requireNonNull(montants, "montants");
        Objects.requireNonNull(ecart, "ecart");
    }
}
