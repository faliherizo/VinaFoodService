package ca.vinaitsolution.vinafoodservice.synchronisation.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Portions d'un mets à un repas : planifiées (celles lues), produites et servies, motif d'écart, instant de la lecture des données. */
public record ProductionSynchronisationDemande(UUID siteId, LocalDate jour, UUID typeRepasId, UUID recetteId, BigDecimal planifiee,
                                               BigDecimal produite, BigDecimal servie, String motifEcart, Instant luLe) {
}
