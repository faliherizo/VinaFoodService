package ca.vinaitsolution.vinafoodservice.prevision.api.dto;

import java.time.LocalDate;
import java.util.UUID;

/** Présence réelle d'un repas : site, jour, type de repas, nombre de personnes servies (VF-16). */
public record PresenceReelleDemande(UUID siteId, LocalDate jour, UUID typeRepasId, Integer nombre) {
}
