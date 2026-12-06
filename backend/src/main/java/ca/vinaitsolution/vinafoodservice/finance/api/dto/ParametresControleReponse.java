package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.math.BigDecimal;

/** Tolérances d'écart et seuil de double contrôle (nul : aucun), avec leur version. */
public record ParametresControleReponse(BigDecimal tolerancePourcentage, BigDecimal toleranceMontant, BigDecimal seuilDoubleControle,
                                        long version) {
}
