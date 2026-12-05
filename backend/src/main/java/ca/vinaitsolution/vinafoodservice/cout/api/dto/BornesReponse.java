package ca.vinaitsolution.vinafoodservice.cout.api.dto;

import java.math.BigDecimal;
import java.util.UUID;

/** Bornes du coût par portion d'un type de plat et leur version (à renvoyer en {@code If-Match}). */
public record BornesReponse(UUID typePlatId, BigDecimal borneBasse, BigDecimal borneHaute, long version) {
}
