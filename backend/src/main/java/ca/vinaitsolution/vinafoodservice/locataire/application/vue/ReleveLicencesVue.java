package ca.vinaitsolution.vinafoodservice.locataire.application.vue;

import java.time.Instant;
import java.time.LocalDate;

/** Relevé des licences tel que lu (ENF-16) : jour du relevé, décomptes, instant du relevé ; aucune identité. */
public record ReleveLicencesVue(LocalDate jour, long utilisateursActifs, long sitesActifs, Instant releveLe) {
}
