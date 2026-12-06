package ca.vinaitsolution.vinafoodservice.integration.application.vue;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Paiement lu dans le système comptable (VF-27, I8), tel que reçu : référence du document de paiement, fournisseur comptable, numéro de
 * la facture réglée, date et montant.
 */
public record PaiementExterneVue(String reference, String fournisseur, String numeroFacture, LocalDate date, BigDecimal montant) {
}
