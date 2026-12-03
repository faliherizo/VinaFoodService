package ca.vinaitsolution.vinafoodservice.identite.application.vue;

import java.util.UUID;

/** Plage réseau interne du tenant. */
public record PlageReseauVue(UUID id, String plage, String libelle) {
}
