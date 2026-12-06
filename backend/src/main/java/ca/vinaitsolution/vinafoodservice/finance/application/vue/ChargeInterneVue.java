package ca.vinaitsolution.vinafoodservice.finance.application.vue;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Charge interne inscrite au site bénéficiaire à la réception : montant, type de charge du tenant, moment. */
public record ChargeInterneVue(UUID id, BigDecimal montant, UUID typeChargeId, Instant inscriteLe) {
}
