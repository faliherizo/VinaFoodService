package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import java.util.UUID;

/** Contingent présent un jour, avec son effectif. */
public record PresenceContingentVue(UUID id, String nom, int effectif) {
}
