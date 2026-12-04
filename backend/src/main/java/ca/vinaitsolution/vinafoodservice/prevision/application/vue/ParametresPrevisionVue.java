package ca.vinaitsolution.vinafoodservice.prevision.application.vue;

/** Paramètres de prévision du tenant et leur version (VF-16, CA-10). */
public record ParametresPrevisionVue(String strategie, int fenetreJours, int minimumObservations, long version) {
}
