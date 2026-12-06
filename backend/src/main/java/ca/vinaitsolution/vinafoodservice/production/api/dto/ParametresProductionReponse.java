package ca.vinaitsolution.vinafoodservice.production.api.dto;

/** Paramètres de production du tenant et leur version (ETag). */
public record ParametresProductionReponse(int seuilEcartPourcentage, int dureeConservationSurplusJours, long version) {
}
