package ca.vinaitsolution.vinafoodservice.catalogue.api.dto;

import java.math.BigDecimal;
import java.util.UUID;

/** Portion à laquelle se rapportent les valeurs nutritives. */
public record PortionReponse(BigDecimal valeur, UUID uniteId) {
}
