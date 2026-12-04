package ca.vinaitsolution.vinafoodservice.prevision.application.vue;

import java.time.LocalDate;
import java.util.UUID;

/** Cédule telle que listée. */
public record CeduleVue(UUID id, UUID siteId, int joursPresents, int joursAbsents, LocalDate premiereArrivee) {
}
