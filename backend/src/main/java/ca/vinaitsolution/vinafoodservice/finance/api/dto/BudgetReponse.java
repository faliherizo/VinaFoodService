package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Budget d'un site pour un exercice et un prestataire : période de service (ADR 0173), révision courante, révision approuvée (nulle si
 * aucune), montant annuel courant.
 */
public record BudgetReponse(UUID id, UUID siteId, String siteNom, UUID prestataireId, String prestataireNom, int exercice, LocalDate periodeDu,
                            LocalDate periodeAu, String etat, int revision, Integer revisionApprouvee, BigDecimal montantAnnuel, String devise,
                            long version) {
}
