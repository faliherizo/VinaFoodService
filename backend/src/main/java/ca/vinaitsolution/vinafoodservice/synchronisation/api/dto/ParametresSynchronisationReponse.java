package ca.vinaitsolution.vinafoodservice.synchronisation.api.dto;

/** Durée de vie hors ligne du tenant (heures), ses bornes et sa version (ETag). */
public record ParametresSynchronisationReponse(int dureeHorsLigneHeures, int dureeMinimumHeures, int dureeMaximumHeures, long version) {
}
