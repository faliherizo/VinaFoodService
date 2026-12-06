package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.time.LocalDate;
import java.util.List;

/** Simuler un scénario (VF-20) : premier jour (aujourd'hui par défaut), 1 à 28 jours (14 par défaut), au plus 10 variations. */
public record SimulationDemande(LocalDate date, Integer horizonJours, List<VariationSimulationDemande> variations) {
}
