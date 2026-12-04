package ca.vinaitsolution.vinafoodservice.catalogue.api.dto;

import java.math.BigDecimal;
import java.util.UUID;

/** Portion déclarée : quantité et unité du tenant. */
public record PortionDemande(BigDecimal valeur, UUID uniteId) {
}
