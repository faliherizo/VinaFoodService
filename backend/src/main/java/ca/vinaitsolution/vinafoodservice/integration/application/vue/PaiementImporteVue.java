package ca.vinaitsolution.vinafoodservice.integration.application.vue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Paiement du système comptable remis à la finance (port publié {@code CibleComptable}, VF-27) : fait (identifiant stable tiré de la
 * référence du document, gage d'idempotence), référence, fournisseur, numéro de la facture réglée, date et montant.
 */
public record PaiementImporteVue(UUID fait, String reference, UUID fournisseur, String numeroFacture, LocalDate date, BigDecimal montant) {
}
