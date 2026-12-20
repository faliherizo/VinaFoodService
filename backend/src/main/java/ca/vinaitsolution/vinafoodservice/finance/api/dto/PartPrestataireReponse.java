package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Part d'un prestataire dans la consommation d'un site (ADR 0173) : son budget sur sa période de service, et les seules écritures que
 * cette période couvre — budget annuel et au jour, réalisé, engagé, disponible, écart en % (nul sans budget au jour) et statut.
 */
public record PartPrestataireReponse(UUID budgetId, UUID prestataireId, String prestataireNom, LocalDate du, LocalDate au,
                                     String etatBudget, BigDecimal budgetAnnuel, BigDecimal budgetAuJour, BigDecimal realise,
                                     BigDecimal engage, BigDecimal disponible, BigDecimal ecartPourcentage, String statut) {
}
