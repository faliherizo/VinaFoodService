package ca.vinaitsolution.vinafoodservice.inventaire.application.vue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** Surplus de production vu de l'inventaire (couche anticorruption) : site, mets, portions, jour du repas et date limite. */
public record SurplusInventaireVue(UUID id, UUID siteId, String nomMets, BigDecimal portions, LocalDate jour, LocalDate utiliserAuPlusTard) {
}
