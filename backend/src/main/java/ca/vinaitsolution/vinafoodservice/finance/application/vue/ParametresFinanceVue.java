package ca.vinaitsolution.vinafoodservice.finance.application.vue;

import java.math.BigDecimal;
import java.util.Optional;

/** Paramètres financiers du tenant : seuil, devise de tenue (code ISO 4217) et version (0 : jamais enregistrés, aucun seuil, CAD). */
public record ParametresFinanceVue(Optional<BigDecimal> seuilApprobation, String deviseTenue, long version) {
}
