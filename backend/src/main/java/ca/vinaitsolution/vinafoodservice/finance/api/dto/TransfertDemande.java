package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Nouveau transfert : nature ({@code DENREES} ou {@code PRODUCTION_CENTRALISEE}), sites, type de charge interne et lignes (denrée en
 * unité principale ou mets en portions).
 */
public record TransfertDemande(String nature, UUID siteEmetteurId, UUID siteBeneficiaireId, UUID typeChargeId,
                               List<LigneEnvoiDemande> lignes) {

    /** Objet transféré, quantité et lots désignés d'une denrée (facultatifs : sinon premier périmé, premier sorti). */
    public record LigneEnvoiDemande(UUID objetId, BigDecimal quantite, List<LotDesigneDemande> lots) {
    }

    /** Lot du site émetteur et quantité qui en sort. */
    public record LotDesigneDemande(UUID lotId, BigDecimal quantite) {
    }
}
