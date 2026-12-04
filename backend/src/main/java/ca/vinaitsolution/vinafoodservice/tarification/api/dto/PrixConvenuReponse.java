package ca.vinaitsolution.vinafoodservice.tarification.api.dto;

import java.math.BigDecimal;
import java.util.UUID;

/** Prix convenu d'un article : code produit, désignation, format, prix et tolérance (en %). */
public record PrixConvenuReponse(UUID articleId, String codeProduit, String designation, String format, BigDecimal prix,
                                 BigDecimal tolerance) {
}
