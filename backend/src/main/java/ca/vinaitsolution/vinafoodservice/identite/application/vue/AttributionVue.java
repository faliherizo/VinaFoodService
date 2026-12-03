package ca.vinaitsolution.vinafoodservice.identite.application.vue;

import java.util.Optional;
import java.util.UUID;

/** Attribution d'un utilisateur ; {@code installationId} vide = tout le tenant. */
public record AttributionVue(UUID id, UUID roleId, String codeRole, Optional<UUID> installationId) {
}
