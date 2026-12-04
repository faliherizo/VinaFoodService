package ca.vinaitsolution.vinafoodservice.recette.api.dto;

import java.math.BigDecimal;
import java.util.UUID;

/** Quantité dans une unité. */
public record QuantiteReponse(BigDecimal valeur, UUID uniteId) {
}
