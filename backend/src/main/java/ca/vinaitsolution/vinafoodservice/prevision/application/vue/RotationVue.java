package ca.vinaitsolution.vinafoodservice.prevision.application.vue;

import java.util.UUID;

/** Cédule en vigueur d'un contingent sur un site, publiée aux autres modules. */
public record RotationVue(UUID contingentId, String nom, int effectif, int joursPresents, int joursAbsents) {
}
