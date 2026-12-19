package ca.vinaitsolution.vinafoodservice.synchronisation.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Sortie du congélateur d'un surplus congelé : portions sorties, instant de la lecture des données. */
public record SortieCongelationSynchronisationDemande(UUID congelationId, BigDecimal portions, Instant luLe) {
}
