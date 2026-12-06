package ca.vinaitsolution.vinafoodservice.prevision.api.dto;

/** Paramètres des quantités recommandées du tenant et leur version (VF-18, ADR 0040). */
public record ParametresQuantitesReponse(String strategie, int fenetreJours, int minimumObservations, boolean deduireSurplus,
                                         long version) {
}
