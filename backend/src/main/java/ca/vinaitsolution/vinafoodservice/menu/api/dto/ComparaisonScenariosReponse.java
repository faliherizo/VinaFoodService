package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.util.List;

/** Scénarios enregistrés comparés côte à côte, recalculés sur la même période (VF-20). */
public record ComparaisonScenariosReponse(List<SimulationReponse> simulations) {
}
