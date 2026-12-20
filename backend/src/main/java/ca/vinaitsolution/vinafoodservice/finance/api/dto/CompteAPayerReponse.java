package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Compte à payer d'une facture : montant facturé, débours constatés et solde dans la devise de tenue ; conversion d'une facture
 * étrangère (absente sinon).
 */
public record CompteAPayerReponse(UUID factureId, String numero, LocalDate date, String fournisseurNom, UUID siteId, String siteNom,
                                  BigDecimal montant, BigDecimal debourse, BigDecimal solde, String devise, ConversionDeviseReponse conversion) {
}
