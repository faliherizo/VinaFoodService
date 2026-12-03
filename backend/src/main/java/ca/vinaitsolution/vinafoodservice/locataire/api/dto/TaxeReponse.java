package ca.vinaitsolution.vinafoodservice.locataire.api.dto;

import java.math.BigDecimal;
import java.util.UUID;

/** Taxe de la plateforme (MT-10 c). */
public record TaxeReponse(UUID id, String code, String libelle, BigDecimal taux, int ordre, boolean estActive) {
}
