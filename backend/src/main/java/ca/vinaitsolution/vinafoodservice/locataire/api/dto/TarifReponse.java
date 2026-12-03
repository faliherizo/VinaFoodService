package ca.vinaitsolution.vinafoodservice.locataire.api.dto;

import java.math.BigDecimal;
import java.util.Map;

/** Tarif d'une offre (MT-10 c) : abonnement par période, licence en sus, prix par module optionnel. */
public record TarifReponse(BigDecimal abonnement, BigDecimal licenceEnSus, Map<String, BigDecimal> modules) {
}
