package ca.vinaitsolution.vinafoodservice.prevision.api.dto;

/** Paramètres de prévision du tenant et leur version (VF-16, ADR 0040). */
public record ParametresPrevisionReponse(String strategie, int fenetreJours, int minimumObservations, long version) {
}
