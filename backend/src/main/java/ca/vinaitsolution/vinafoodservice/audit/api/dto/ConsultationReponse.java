package ca.vinaitsolution.vinafoodservice.audit.api.dto;

import java.time.Instant;
import java.util.UUID;

/** Consultation sensible : acteur, nature, patient et élément (identifiants internes), motif (ou null), moment. */
public record ConsultationReponse(UUID id, String acteur, String nature, UUID patient, UUID element, String motif, Instant horodatage) {
}
