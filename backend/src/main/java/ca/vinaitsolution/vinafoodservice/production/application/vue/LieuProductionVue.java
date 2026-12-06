package ca.vinaitsolution.vinafoodservice.production.application.vue;

import java.util.Optional;
import java.util.UUID;

/** Lieu de stockage d'un site, avec son type (sec, réfrigéré, congélateur…) : la conservation d'un surplus en découle. */
public record LieuProductionVue(UUID id, String code, String nom, Optional<UUID> typeId) {
}
