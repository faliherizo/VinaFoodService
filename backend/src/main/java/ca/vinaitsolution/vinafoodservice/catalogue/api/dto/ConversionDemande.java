package ca.vinaitsolution.vinafoodservice.catalogue.api.dto;

import java.math.BigDecimal;
import java.util.UUID;

/** « 1 unité = facteur × unité principale ». */
public record ConversionDemande(UUID uniteId, BigDecimal facteur) {
}
