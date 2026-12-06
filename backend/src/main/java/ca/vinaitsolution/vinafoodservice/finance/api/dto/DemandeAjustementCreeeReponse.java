package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.math.BigDecimal;
import java.util.UUID;

/** Demande préparée (brouillon) : identifiant, numéro, nature et montant. */
public record DemandeAjustementCreeeReponse(UUID id, String numero, String nature, BigDecimal montant) {
}
