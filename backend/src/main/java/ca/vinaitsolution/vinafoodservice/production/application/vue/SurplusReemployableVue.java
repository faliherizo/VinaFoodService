package ca.vinaitsolution.vinafoodservice.production.application.vue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** Surplus du registre publié au menu pour son réemploi (VF-19, EF-48) : site, recette du mets, nom, portions, jour, date limite. */
public record SurplusReemployableVue(UUID id, UUID siteId, UUID recetteId, String nomMets, BigDecimal portions, LocalDate jour,
                                     LocalDate utiliserAuPlusTard) {
}
