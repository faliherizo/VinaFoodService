package ca.vinaitsolution.vinafoodservice.production.application.vue;

import java.util.UUID;

/** Mets du bottin : recette ayant une version active, et son nom. */
public record MetsProductionVue(UUID id, String nom) {
}
