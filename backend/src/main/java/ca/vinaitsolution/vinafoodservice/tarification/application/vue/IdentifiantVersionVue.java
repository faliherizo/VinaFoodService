package ca.vinaitsolution.vinafoodservice.tarification.application.vue;

import java.util.UUID;

/** Identifiant de ce qu'une commande a ajouté et nouvelle version de l'agrégat (201 et ETag). */
public record IdentifiantVersionVue(UUID id, long version) {
}
