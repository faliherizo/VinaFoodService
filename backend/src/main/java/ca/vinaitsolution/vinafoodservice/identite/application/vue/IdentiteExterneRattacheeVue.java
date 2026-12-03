package ca.vinaitsolution.vinafoodservice.identite.application.vue;

import java.util.UUID;

/** Identité externe rattachée à un compte, pour l'administrateur du tenant. */
public record IdentiteExterneRattacheeVue(UUID id, String emetteur, String sujetExterne) {
}
