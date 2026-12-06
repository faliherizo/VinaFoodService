package ca.vinaitsolution.vinafoodservice.prevision.application.vue;

/** Paramètres des quantités recommandées du tenant et leur version (VF-18). */
public record ParametresQuantitesVue(String strategie, int fenetreJours, int minimumObservations, boolean deduireSurplus, long version) {
}
