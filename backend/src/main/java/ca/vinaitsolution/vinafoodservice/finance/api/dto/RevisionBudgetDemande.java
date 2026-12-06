package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.math.BigDecimal;
import java.util.List;

/** Nouvelle répartition mensuelle d'un budget : douze montants. */
public record RevisionBudgetDemande(List<BigDecimal> montants) {
}
