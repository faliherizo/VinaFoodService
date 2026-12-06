package ca.vinaitsolution.vinafoodservice.inventaire.application.vue;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/** Lot tel que lu : denrée, unité, numéro, péremption, lieu, jour de congélation, quantité restante, création. */
public record LotLuVue(UUID id, UUID denreeId, UUID uniteId, Optional<String> numero, Optional<LocalDate> peremption,
                       Optional<UUID> lieuId, Optional<LocalDate> congeleLe, BigDecimal restant, Instant creeLe) {
}
