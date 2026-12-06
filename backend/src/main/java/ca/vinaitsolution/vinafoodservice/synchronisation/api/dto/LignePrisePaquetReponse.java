package ca.vinaitsolution.vinafoodservice.synchronisation.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Denrée à compter, unité principale, compte inscrit (unité principale) et instant de ce compte (absents sans compte). */
public record LignePrisePaquetReponse(UUID denreeId, String denreeNom, UUID uniteId, BigDecimal quantite, Instant compteeLe) {
}
