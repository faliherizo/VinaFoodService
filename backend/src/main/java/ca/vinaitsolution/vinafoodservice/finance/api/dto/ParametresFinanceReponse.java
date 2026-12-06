package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.math.BigDecimal;

/** Seuil d'approbation (absent : aucun) et version (aussi rendue en {@code ETag}). */
public record ParametresFinanceReponse(BigDecimal seuilApprobation, long version) {
}
