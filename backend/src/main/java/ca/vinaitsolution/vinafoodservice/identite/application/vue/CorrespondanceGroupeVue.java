package ca.vinaitsolution.vinafoodservice.identite.application.vue;

import java.util.UUID;

/** Correspondance groupe d'annuaire → rôle du tenant. */
public record CorrespondanceGroupeVue(UUID id, String groupe, UUID roleId) {
}
