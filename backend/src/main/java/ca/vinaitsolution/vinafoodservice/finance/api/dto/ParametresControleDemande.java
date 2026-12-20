package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.math.BigDecimal;

/**
 * Tolérances d'écart du tenant (pourcentage et dollars), seuil de double contrôle de l'émission (facultatif) et qui répond aux demandes
 * émises : {@code ACHETEUR}, {@code FOURNISSEUR} ou {@code LES_DEUX} (absent : {@code LES_DEUX}).
 */
public record ParametresControleDemande(BigDecimal tolerancePourcentage, BigDecimal toleranceMontant, BigDecimal seuilDoubleControle,
                                        String reponseDemandes) {
}
