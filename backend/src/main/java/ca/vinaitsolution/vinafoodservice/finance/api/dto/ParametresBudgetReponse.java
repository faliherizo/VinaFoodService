package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.math.BigDecimal;

/** Seuils d'alerte du tenant (5 et 10 % s'ils n'ont jamais été enregistrés) et leur version. */
public record ParametresBudgetReponse(BigDecimal seuilAvertissement, BigDecimal seuilCritique, long version) {
}
