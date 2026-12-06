package ca.vinaitsolution.vinafoodservice.synchronisation.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Compte d'une denrée à une prise : quantité dans l'unité donnée, confirmation d'un écart, instant de la lecture des données. */
public record CompteSynchronisationDemande(UUID priseId, UUID denreeId, BigDecimal quantite, UUID uniteId, Boolean estConfirme,
                                           Instant luLe) {
}
