package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import java.util.UUID;

/** Cédule en vigueur d'un contingent du site, facteur du calage (ADR 0104). */
public record CeduleCalageVue(UUID contingentId, String nom, int joursPresents, int joursAbsents) {
}
