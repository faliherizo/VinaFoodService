package ca.vinaitsolution.vinafoodservice.production.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** Surplus d'un repas : mets, portions, lieu de rangement et date limite facultative (par défaut : la durée du tenant). */
public record SurplusDemande(UUID siteId, LocalDate jour, UUID typeRepasId, UUID recetteId, BigDecimal portions,
                             LocalDate utiliserAuPlusTard, UUID lieuId) {
}
