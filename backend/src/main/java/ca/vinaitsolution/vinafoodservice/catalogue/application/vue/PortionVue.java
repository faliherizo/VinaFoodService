package ca.vinaitsolution.vinafoodservice.catalogue.application.vue;

import java.math.BigDecimal;
import java.util.UUID;

/** Portion déclarée à laquelle se rapportent les valeurs nutritives : quantité dans une unité du tenant. */
public record PortionVue(BigDecimal valeur, UUID uniteId) {
}
