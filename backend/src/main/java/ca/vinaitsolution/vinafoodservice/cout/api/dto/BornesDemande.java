package ca.vinaitsolution.vinafoodservice.cout.api.dto;

import java.math.BigDecimal;

/** Nouvelles bornes du coût par portion : {@code 0,01 ≤ borneBasse < borneHaute ≤ 10 000}, au cent. */
public record BornesDemande(BigDecimal borneBasse, BigDecimal borneHaute) {
}
