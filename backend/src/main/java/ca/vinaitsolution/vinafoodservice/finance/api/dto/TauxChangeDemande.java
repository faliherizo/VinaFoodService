package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Taux de change à ajouter : devise ISO 4217 (autre que la devise de tenue), date d'effet et taux vers la devise de tenue. */
public record TauxChangeDemande(String devise, LocalDate dateEffet, BigDecimal taux) {
}
