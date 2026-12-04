package ca.vinaitsolution.vinafoodservice.tarification.api.dto;

import java.math.BigDecimal;

/** Prix convenu d'un article du fournisseur du contrat, et la tolérance admise (en %). */
public record PrixConvenuDemande(String codeProduit, BigDecimal prix, BigDecimal tolerance) {
}
