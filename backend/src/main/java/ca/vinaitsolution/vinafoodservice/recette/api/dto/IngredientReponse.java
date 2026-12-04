package ca.vinaitsolution.vinafoodservice.recette.api.dto;

import java.math.BigDecimal;
import java.util.UUID;

/** Ingrédient mis à l'échelle : saisie, denrée, quantité à produire et, si convertible, en unité principale. */
public record IngredientReponse(int rang, UUID denreeId, String code, String nom, BigDecimal quantite, UUID uniteId, String precision,
                                BigDecimal quantiteAProduire, QuantiteReponse enUnitePrincipale, boolean conversionAbsente) {
}
