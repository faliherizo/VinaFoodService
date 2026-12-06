package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.math.BigDecimal;

/** Seuils d'alerte de l'écart au budget, en pour cent. */
public record ParametresBudgetDemande(BigDecimal seuilAvertissement, BigDecimal seuilCritique) {
}
