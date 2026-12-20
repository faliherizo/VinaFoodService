package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.math.BigDecimal;

/**
 * Seuil d'approbation des transferts (absent : aucun transfert n'attend d'approbation) et devise de tenue, code ISO 4217 (absente :
 * inchangée).
 */
public record ParametresFinanceDemande(BigDecimal seuilApprobation, String deviseTenue) {
}
