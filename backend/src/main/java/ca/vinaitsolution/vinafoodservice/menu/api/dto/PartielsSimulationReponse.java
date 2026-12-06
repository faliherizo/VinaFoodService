package ca.vinaitsolution.vinafoodservice.menu.api.dto;

/** Coût et achats partiels (un minimum : un mets inconnu, un ingrédient non chiffré), à la référence et au scénario. */
public record PartielsSimulationReponse(boolean coutReference, boolean coutScenario, boolean achatsReference, boolean achatsScenario) {
}
