package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Conversion d'une facture étrangère (ADR 0172) : sa devise, son montant d'origine, le taux appliqué vers la devise de tenue et la date
 * d'effet de ce taux. Absente pour une facture dans la devise de tenue.
 */
public record ConversionDeviseReponse(String devise, BigDecimal montant, BigDecimal taux, LocalDate dateEffet) {
}
