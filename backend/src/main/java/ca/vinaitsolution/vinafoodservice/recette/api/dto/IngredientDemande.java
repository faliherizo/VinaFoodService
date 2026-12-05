package ca.vinaitsolution.vinafoodservice.recette.api.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** Ingrédient du brouillon : denrée, quantité, unité, précision ; substituts facultatifs (composante substituable, EF-02). */
public record IngredientDemande(UUID denreeId, BigDecimal quantite, UUID uniteId, String precision, List<SubstitutDemande> substituts) {
}
