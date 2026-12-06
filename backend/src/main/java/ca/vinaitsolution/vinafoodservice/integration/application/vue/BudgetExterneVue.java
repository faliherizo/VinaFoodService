package ca.vinaitsolution.vinafoodservice.integration.application.vue;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Budget lu dans le système comptable (VF-27, I7), tel que reçu : référence du document, centre de coûts, exercice, douze montants
 * mensuels et devise. Chaque valeur peut manquer ou être invalide : la finance la juge à l'import.
 */
public record BudgetExterneVue(String reference, String centreCouts, int exercice, List<BigDecimal> montants, String devise) {

    public BudgetExterneVue {
        montants = montants == null ? List.of() : Collections.unmodifiableList(new ArrayList<>(montants));
    }
}
