package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Débours constaté sur une facture : date, montant, référence du paiement facultative. */
public record DeboursDemande(LocalDate date, BigDecimal montant, String reference) {
}
