package ca.vinaitsolution.vinafoodservice.cout.api.dto;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Bornes du coût par portion d'un type de plat, dans la devise de tenue du tenant (code ISO 4217, VF-88), et leur version (à
 * renvoyer en {@code If-Match}).
 */
public record BornesReponse(UUID typePlatId, BigDecimal borneBasse, BigDecimal borneHaute, String devise, long version) {
}
