package ca.vinaitsolution.vinafoodservice.synchronisation.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** Surplus d'un mets à un repas : portions, lieu de rangement, date limite (calculée sans valeur). */
public record SurplusSynchronisationDemande(UUID siteId, LocalDate jour, UUID typeRepasId, UUID recetteId, BigDecimal portions,
                                            UUID lieuId, LocalDate utiliserAuPlusTard) {
}
