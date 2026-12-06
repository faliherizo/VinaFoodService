package ca.vinaitsolution.vinafoodservice.production.application.vue;

/** Paramètres de production du tenant et leur version (ADR 0040). */
public record ParametresProductionVue(int seuilEcartPourcentage, int dureeConservationSurplusJours, long version) {
}
