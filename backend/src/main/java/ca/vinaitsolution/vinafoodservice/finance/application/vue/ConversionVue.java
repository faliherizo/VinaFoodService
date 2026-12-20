package ca.vinaitsolution.vinafoodservice.finance.application.vue;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Conversion d'une facture étrangère, facteur publié (ADR 0104, 0172) : sa devise, son montant d'origine, le taux appliqué vers la
 * devise de tenue et la date d'effet de ce taux.
 */
public record ConversionVue(String devise, BigDecimal montant, BigDecimal taux, LocalDate dateEffet) {
}
