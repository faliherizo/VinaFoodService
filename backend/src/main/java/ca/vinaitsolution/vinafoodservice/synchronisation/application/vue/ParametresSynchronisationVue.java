package ca.vinaitsolution.vinafoodservice.synchronisation.application.vue;

/** Durée de vie hors ligne du tenant (heures) et sa version (ADR 0040) ; version 0 tant que le tenant garde la valeur par défaut. */
public record ParametresSynchronisationVue(int dureeHorsLigneHeures, long version) {
}
