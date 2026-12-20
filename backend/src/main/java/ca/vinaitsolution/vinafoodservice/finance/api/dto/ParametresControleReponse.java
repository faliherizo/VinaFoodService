package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.math.BigDecimal;

/** Tolérances d'écart, seuil de double contrôle (nul : aucun) et canaux de réponse admis aux demandes, avec leur version. */
public record ParametresControleReponse(BigDecimal tolerancePourcentage, BigDecimal toleranceMontant, BigDecimal seuilDoubleControle,
                                        String reponseDemandes, long version) {
}
