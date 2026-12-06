package ca.vinaitsolution.vinafoodservice.prevision.application.vue;

/** Paramètres de la popularité du tenant et leur version (VF-17). */
public record ParametresPopulariteVue(String strategie, int fenetreJours, int ecartSaisonJours, int minimumObservations, long version) {
}
