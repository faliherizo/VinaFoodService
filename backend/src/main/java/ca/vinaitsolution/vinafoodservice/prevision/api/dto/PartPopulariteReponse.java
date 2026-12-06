package ca.vinaitsolution.vinafoodservice.prevision.api.dto;

import java.math.BigDecimal;
import java.util.UUID;

/** Part prévue d'un type de plat, en pourcentage (une décimale), et son intervalle (± un écart type). */
public record PartPopulariteReponse(UUID typePlatId, BigDecimal pourcentage, BigDecimal minimum, BigDecimal maximum) {
}
