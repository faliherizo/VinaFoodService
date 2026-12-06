package ca.vinaitsolution.vinafoodservice.prevision.api.dto;

/** Réglage de la popularité : stratégie, fenêtre d'historique, demi-largeur de la saison, minimum d'observations (VF-17). */
public record ParametresPopulariteDemande(String strategie, Integer fenetreJours, Integer ecartSaisonJours, Integer minimumObservations) {
}
