package ca.vinaitsolution.vinafoodservice.tarification.application.vue;

import java.math.BigDecimal;
import java.util.UUID;

/** Prix convenu d'un article : article, code produit, désignation, format, prix et tolérance. */
public record PrixConvenuVue(UUID articleId, String codeProduit, String designation, String format, BigDecimal prix, BigDecimal tolerance) {
}
