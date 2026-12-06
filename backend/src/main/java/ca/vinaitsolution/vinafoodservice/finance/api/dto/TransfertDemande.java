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

    /** Objet transféré et quantité. */
    public record LigneEnvoiDemande(UUID objetId, BigDecimal quantite) {
    }
}
