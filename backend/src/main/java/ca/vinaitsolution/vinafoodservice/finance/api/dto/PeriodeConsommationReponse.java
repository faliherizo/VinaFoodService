package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Période de l'exercice selon la fréquence : budget réparti, réalisé et engagé. */
public record PeriodeConsommationReponse(String code, LocalDate du, LocalDate au, BigDecimal budget, BigDecimal realise, BigDecimal engage) {
}
