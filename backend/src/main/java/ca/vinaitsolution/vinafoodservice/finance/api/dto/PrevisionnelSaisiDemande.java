package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.math.BigDecimal;

/** Prévisionnel hebdomadaire saisi par le prestataire pour un site. */
public record PrevisionnelSaisiDemande(BigDecimal montant) {
}
