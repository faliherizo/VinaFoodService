package ca.vinaitsolution.vinafoodservice.finance.application.vue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/**
 * Facture à payer (EF-51) : numéro, date, fournisseur, site, montant facturé et débours saisis dans la devise de tenue, cette devise ;
 * son solde ; la conversion d'une facture étrangère (ADR 0172).
 */
public record CompteAPayerVue(UUID factureId, Piece piece, EcritureVue.Lieu lieu, BigDecimal montant, BigDecimal debourse, String devise,
                              Optional<ConversionVue> conversion) {

    /** Numéro, date et fournisseur de la facture. */
    public record Piece(String numero, LocalDate date, String fournisseurNom) {
    }

    public BigDecimal solde() {
        return montant.subtract(debourse);
    }

    public CompteAPayerVue avecSiteNom(String nom) {
        return new CompteAPayerVue(factureId, piece, new EcritureVue.Lieu(lieu.siteId(), nom), montant, debourse, devise, conversion);
    }
}
