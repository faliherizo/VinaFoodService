package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.math.BigDecimal;

/** Seuil d'approbation des transferts, en dollars ; absent : aucun transfert n'attend d'approbation. */
public record ParametresFinanceDemande(BigDecimal seuilApprobation) {
}
