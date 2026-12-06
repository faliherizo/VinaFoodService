package ca.vinaitsolution.vinafoodservice.pilotage.api.dto;

import java.util.List;

/** Évolution d'un rapport (EF-16), du plus ancien au plus récent. */
public record EvolutionReponse(String rapport, String periodicite, List<PointEvolutionReponse> points) {
}
