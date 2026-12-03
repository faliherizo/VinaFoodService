package ca.vinaitsolution.vinafoodservice.portabilite.application.vue;

import java.time.Instant;
import java.util.UUID;

/** Export consigné : acteur, motif, moment de la demande. */
public record ExportVue(UUID id, String acteur, String motif, Instant demandeeLe) {
}
