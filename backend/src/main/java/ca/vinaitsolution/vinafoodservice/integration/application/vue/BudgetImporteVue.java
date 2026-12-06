package ca.vinaitsolution.vinafoodservice.integration.application.vue;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Budget du système comptable remis à la finance (port publié {@code CibleComptable}, VF-27), le centre de coûts traduit en site :
 * référence du document, site, exercice, douze montants mensuels (une valeur peut manquer) et devise.
 */
public record BudgetImporteVue(String reference, UUID site, int exercice, List<BigDecimal> montants, String devise) {

    public BudgetImporteVue {
        montants = Collections.unmodifiableList(new ArrayList<>(montants));
    }
}
