package ca.vinaitsolution.vinafoodservice.recette.api.dto;

import java.math.BigDecimal;
import java.util.UUID;

/** Ingrédient du brouillon : denrée, quantité, unité, précision. */
public record IngredientDemande(UUID denreeId, BigDecimal quantite, UUID uniteId, String precision) {
}
