package ca.vinaitsolution.vinafoodservice.pilotage.api.dto;

import java.math.BigDecimal;

/** Facteur publié d'un indicateur (ADR 0104) : code stable et valeur. */
public record FacteurIndicateurReponse(String code, BigDecimal valeur) {
}
