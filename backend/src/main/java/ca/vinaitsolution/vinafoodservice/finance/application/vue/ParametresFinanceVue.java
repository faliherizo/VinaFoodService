package ca.vinaitsolution.vinafoodservice.finance.application.vue;

import java.math.BigDecimal;
import java.util.Optional;

/** Paramètres financiers du tenant et leur version (0 : jamais enregistrés, aucun seuil). */
public record ParametresFinanceVue(Optional<BigDecimal> seuilApprobation, long version) {
}
