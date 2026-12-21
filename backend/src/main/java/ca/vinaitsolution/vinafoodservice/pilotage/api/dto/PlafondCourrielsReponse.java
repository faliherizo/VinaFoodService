package ca.vinaitsolution.vinafoodservice.pilotage.api.dto;

/** Plafond quotidien des courriels d'avis par personne et ses bornes (VF-59). */
public record PlafondCourrielsReponse(int plafondQuotidien, int minimum, int maximum) {
}
