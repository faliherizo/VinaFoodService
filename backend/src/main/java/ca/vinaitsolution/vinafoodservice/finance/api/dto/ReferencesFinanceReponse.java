package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Référentiels de l'écran des transferts : types de charges internes et unités du tenant, sites (lisibles et émetteurs selon la
 * portée), seuil d'approbation et rôles de catalogue non désignés.
 */
public record ReferencesFinanceReponse(List<ValeurFinanceReponse> typesCharge, List<ValeurFinanceReponse> unites,
                                       List<SiteTransfertReponse> sites, BigDecimal seuilApprobation, List<String> cataloguesManquants) {

    /** Valeur d'un catalogue : libellés par langue, en vigueur ou retirée. */
    public record ValeurFinanceReponse(UUID id, String code, Map<String, String> libelles, boolean enVigueur) {
    }

    /** Site du tenant : ouvert, lisible par l'utilisateur, émetteur possible pour lui. */
    public record SiteTransfertReponse(UUID id, String code, String nom, boolean actif, boolean lisible, boolean emetteur) {
    }
}
