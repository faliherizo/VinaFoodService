package ca.vinaitsolution.vinafoodservice.catalogue.application.vue;

import java.math.BigDecimal;
import java.util.UUID;

/** « 1 unité = facteur × unité principale » (ADR 0103). */
public record ConversionVue(UUID uniteId, BigDecimal facteur) {
}
