package ca.vinaitsolution.vinafoodservice.production.api.dto;

/** Seuil d'écart (0 à 100 %) et durée de conservation des surplus (1 à 30 jours). */
public record ParametresProductionDemande(Integer seuilEcartPourcentage, Integer dureeConservationSurplusJours) {
}
