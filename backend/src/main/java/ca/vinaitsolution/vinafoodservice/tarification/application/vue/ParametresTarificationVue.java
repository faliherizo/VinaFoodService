package ca.vinaitsolution.vinafoodservice.tarification.application.vue;

/** Seuil de variation du tenant (pourcentage entier) et sa version. */
public record ParametresTarificationVue(int seuilVariation, long version) {
}
