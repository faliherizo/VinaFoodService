package ca.vinaitsolution.vinafoodservice.audit.application.vue;

import java.time.Instant;
import java.util.Optional;

/** Activité d'un acteur depuis un instant : consultations consignées, patients distincts, première consultation de la période. */
public record ActiviteActeurVue(long consultations, long patients, Optional<Instant> premiere) {
}
