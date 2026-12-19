package ca.vinaitsolution.vinafoodservice.synchronisation.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** Mise au congélateur d'un surplus : portions, jour de congélation, durée de conservation, lieu et précision de l'emplacement. */
public record CongelationSynchronisationDemande(UUID siteId, UUID surplusId, BigDecimal portions, LocalDate congeleLe, UUID dureeId,
                                                UUID lieuId, String precision) {
}
