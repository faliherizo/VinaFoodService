package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.math.BigDecimal;

/** Seuil d'approbation (absent : aucun), devise de tenue et version (aussi rendue en {@code ETag}). */
public record ParametresFinanceReponse(BigDecimal seuilApprobation, String deviseTenue, long version) {
}
