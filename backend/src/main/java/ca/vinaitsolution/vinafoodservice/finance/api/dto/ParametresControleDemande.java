package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.math.BigDecimal;

/** Tolérances d'écart du tenant (pourcentage et dollars) et seuil de double contrôle de l'émission (facultatif). */
public record ParametresControleDemande(BigDecimal tolerancePourcentage, BigDecimal toleranceMontant, BigDecimal seuilDoubleControle) {
}
