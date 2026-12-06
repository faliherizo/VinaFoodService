package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.time.LocalDate;
import java.util.List;

/** Enregistrer un scénario (VF-20) : nom (1 à 120 caractères), période et variations comme pour simuler. */
public record ScenarioSimulationDemande(String nom, LocalDate date, Integer horizonJours, List<VariationSimulationDemande> variations) {
}
