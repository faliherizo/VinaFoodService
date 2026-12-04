package ca.vinaitsolution.vinafoodservice.prevision.api.dto;

/** Réglage de la prévision : stratégie (contingents, correction-ecarts), fenêtre d'historique, minimum d'observations. */
public record ParametresPrevisionDemande(String strategie, Integer fenetreJours, Integer minimumObservations) {
}
