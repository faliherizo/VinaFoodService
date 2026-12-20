package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Budget d'un site pour un exercice : prestataire affecté, douze montants mensuels, devise (celle de tenue par défaut, seule admise ;
 * ADR 0172) et période de service du prestataire, l'exercice entier sans bornes saisies (ADR 0173).
 */
public record BudgetSaisiDemande(UUID siteId, UUID prestataireId, Integer exercice, List<BigDecimal> montants, String devise,
                                 LocalDate du, LocalDate au) {
}
