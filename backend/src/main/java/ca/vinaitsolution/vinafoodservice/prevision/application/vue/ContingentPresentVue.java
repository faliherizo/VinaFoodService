package ca.vinaitsolution.vinafoodservice.prevision.application.vue;

import java.util.UUID;

/** Contingent présent un jour, avec son effectif. */
public record ContingentPresentVue(UUID id, String nom, int effectif) {
}
