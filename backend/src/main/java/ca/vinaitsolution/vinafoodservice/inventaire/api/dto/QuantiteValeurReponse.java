package ca.vinaitsolution.vinafoodservice.inventaire.api.dto;

import java.math.BigDecimal;

/** Quantité (unité principale) et valeur au cent d'une famille de mouvements. */
public record QuantiteValeurReponse(BigDecimal quantite, BigDecimal valeur) {
}
