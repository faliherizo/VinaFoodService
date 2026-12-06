package ca.vinaitsolution.vinafoodservice.prevision.api.dto;

/** Réglage des quantités recommandées : stratégie, fenêtre d'historique, minimum d'observations, déduction des surplus (VF-18). */
public record ParametresQuantitesDemande(String strategie, Integer fenetreJours, Integer minimumObservations, Boolean deduireSurplus) {
}
