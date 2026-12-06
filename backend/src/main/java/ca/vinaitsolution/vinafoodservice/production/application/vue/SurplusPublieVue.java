package ca.vinaitsolution.vinafoodservice.production.application.vue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** Surplus du registre publié aux autres modules (VF-12 : congélation) : site, mets, portions, jour du repas, date limite. */
public record SurplusPublieVue(UUID id, UUID siteId, String nomMets, BigDecimal portions, LocalDate jour, LocalDate utiliserAuPlusTard) {
}
