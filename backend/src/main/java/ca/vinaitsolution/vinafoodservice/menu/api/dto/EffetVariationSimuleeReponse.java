package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.math.BigDecimal;

/** Effet d'une variation sur un indicateur, mesuré après les variations qui la précèdent (ADR 0151). */
public record EffetVariationSimuleeReponse(int rang, String nature, BigDecimal effet) {
}
