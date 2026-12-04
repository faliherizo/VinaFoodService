package ca.vinaitsolution.vinafoodservice.catalogue.api.dto;

import java.util.List;

/** Conversions de la denrée vers son unité principale ; la liste remplace la précédente. */
public record ConversionsDemande(List<ConversionDemande> conversions) {
}
