package ca.vinaitsolution.vinafoodservice.organisation.application.vue;

import java.util.Optional;
import java.util.UUID;

/** Organisation partenaire telle que listée ; la nature est le nom de la valeur du domaine. */
public record PartenaireVue(UUID id, String code, String nom, String nature, Optional<String> numeroExterne) {
}
