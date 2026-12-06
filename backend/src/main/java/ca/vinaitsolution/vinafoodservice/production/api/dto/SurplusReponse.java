package ca.vinaitsolution.vinafoodservice.production.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Surplus du registre (EF-45), en portions ; {@code productionId} nul sans production du même repas et du même mets ;
 * {@code reemploi} vaut {@code AUCUN_PROPOSE} jusqu'à la recommandation de réemploi (EF-48, VF-19).
 */
public record SurplusReponse(UUID id, LocalDate jour, UUID typeRepasId, UUID recetteId, String nomMets, BigDecimal portions,
                             LocalDate utiliserAuPlusTard, UUID lieuId, String nomLieu, UUID productionId, String reemploi,
                             Instant saisieLe) {
}
