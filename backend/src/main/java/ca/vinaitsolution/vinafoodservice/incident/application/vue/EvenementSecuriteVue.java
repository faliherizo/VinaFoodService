package ca.vinaitsolution.vinafoodservice.incident.application.vue;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** Événement de sécurité tel que lu : origine, rubriques, statut, rapport et moment de la clôture s'il est clos. */
public record EvenementSecuriteVue(UUID id, String nature, String acteurEnCause, Instant signaleLe, String statut, RubriquesVue rubriques,
                                   Optional<RapportVue> rapport, Optional<Instant> closLe) {
}
