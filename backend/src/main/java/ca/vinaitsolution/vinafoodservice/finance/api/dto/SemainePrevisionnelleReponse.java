package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Semaine du prévisionnel : saisi par le prestataire s'il existe, sinon calculé ; réalisé et facteurs. */
public record SemainePrevisionnelleReponse(String semaine, LocalDate du, LocalDate au, BigDecimal previsionnel, BigDecimal calcule,
                                           BigDecimal saisi, String source, BigDecimal realise, FacteursPrevisionnelReponse facteurs) {
}
