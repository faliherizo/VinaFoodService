package ca.vinaitsolution.vinafoodservice.organisation.application.vue;

import java.util.Optional;
import java.util.UUID;

/** Lieu de stockage d'un site, avec son type facultatif (valeur du catalogue désigné). */
public record LieuStockageVue(UUID id, UUID installationId, String code, String nom, Optional<UUID> typeId) {
}
