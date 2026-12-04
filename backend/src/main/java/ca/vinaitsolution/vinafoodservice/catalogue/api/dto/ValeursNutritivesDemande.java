package ca.vinaitsolution.vinafoodservice.catalogue.api.dto;

import java.util.List;

/** Valeurs nutritives : base ({@code CENT_GRAMMES} ou {@code PORTION}), portion, source et nutriments déclarés. */
public record ValeursNutritivesDemande(String base, PortionDemande portion, String source, List<NutrimentDemande> nutriments) {
}
