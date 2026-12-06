package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Facture d'un fournisseur rattachée à une commande envoyée : en-tête et lignes (denrée, quantité et prix unitaire facturés). */
public record FactureFournisseurDemande(String numero, LocalDate dateFacture, String commandeNumero, String devise,
                                        List<LigneFactureDemande> lignes) {

    /** Ligne facturée. */
    public record LigneFactureDemande(UUID denreeId, BigDecimal quantiteFacturee, BigDecimal prixFacture) {
    }
}
