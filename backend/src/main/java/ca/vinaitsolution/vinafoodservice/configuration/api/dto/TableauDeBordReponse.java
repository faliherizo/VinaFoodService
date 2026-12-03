package ca.vinaitsolution.vinafoodservice.configuration.api.dto;

import java.util.List;

/** Composition du tableau de bord : retenus dans l'ordre, disponibles, provenance (défaut du code). */
public record TableauDeBordReponse(List<String> indicateurs, List<String> disponibles, boolean estParDefaut) {
}
