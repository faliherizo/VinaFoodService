package ca.vinaitsolution.vinafoodservice.audit.application.vue;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** Consultation sensible consignée : acteur, nature, personne et élément (identifiants internes, jamais une valeur), motif, moment. */
public record ConsultationVue(UUID id, String acteur, String nature, UUID personne, UUID element, Optional<String> motif, Instant horodatage) {
}
