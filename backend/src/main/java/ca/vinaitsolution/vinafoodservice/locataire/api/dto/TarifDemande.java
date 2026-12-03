package ca.vinaitsolution.vinafoodservice.locataire.api.dto;

import java.math.BigDecimal;
import java.util.Map;

/** Tarif saisi pour une offre (MT-10 c, règle 1). */
public record TarifDemande(BigDecimal abonnement, BigDecimal licenceEnSus, Map<String, BigDecimal> modules) {
}
