package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.math.BigDecimal;

/** Consommation d'un budget (ADR 0104) : budget annuel et au jour, réalisé, engagé, à payer, débours, disponible, écart en % (nul sans budget au jour) et statut. */
public record IndicateursBudgetReponse(BigDecimal budgetAnnuel, BigDecimal budgetAuJour, BigDecimal realise, BigDecimal engage,
                                       BigDecimal aPayer, BigDecimal debours, BigDecimal disponible, BigDecimal ecartPourcentage, String statut) {
}
