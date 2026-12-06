package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.math.BigDecimal;

/** Seuils d'avertissement et critique appliqués à l'écart, en pour cent. */
public record SeuilsBudgetReponse(BigDecimal avertissement, BigDecimal critique) {
}
