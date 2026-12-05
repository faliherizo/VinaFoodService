package ca.vinaitsolution.vinafoodservice.cout.application.vue;

import java.math.BigDecimal;
import java.util.UUID;

/** Bornes du coût par portion d'un type de plat et leur version (ADR 0040). */
public record BornesIntervalleVue(UUID typePlatId, BigDecimal borneBasse, BigDecimal borneHaute, long version) {
}
