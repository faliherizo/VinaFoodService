package ca.vinaitsolution.vinafoodservice.production.application.vue;

import java.util.UUID;

/** Denrée du catalogue : nom, état et unité principale (celle d'une perte de cette denrée). */
public record DenreeProductionVue(UUID id, String nom, boolean estActive, UUID unitePrincipaleId) {
}
