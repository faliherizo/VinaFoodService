package ca.vinaitsolution.vinafoodservice.recette.api.dto;

import java.math.BigDecimal;
import java.util.UUID;

/** Portion servie : valeur et unité. */
public record PortionDemande(BigDecimal valeur, UUID uniteId) {
}
