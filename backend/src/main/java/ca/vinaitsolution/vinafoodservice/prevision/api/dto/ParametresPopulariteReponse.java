package ca.vinaitsolution.vinafoodservice.prevision.api.dto;

/** Paramètres de la popularité du tenant et leur version (VF-17, ADR 0040). */
public record ParametresPopulariteReponse(String strategie, int fenetreJours, int ecartSaisonJours, int minimumObservations,
                                          long version) {
}
