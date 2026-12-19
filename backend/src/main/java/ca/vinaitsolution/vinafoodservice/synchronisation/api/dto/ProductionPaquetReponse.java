package ca.vinaitsolution.vinafoodservice.synchronisation.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Production d'un mets à un repas : portions planifiées, produites et servies (absentes sans saisie), instant de la dernière saisie. */
public record ProductionPaquetReponse(UUID typeRepasId, UUID recetteId, String nomMets, BigDecimal planifiee, BigDecimal produite,
                                      BigDecimal servie, Instant saisieLe) {
}
