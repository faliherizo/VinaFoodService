package ca.vinaitsolution.vinafoodservice.recette.api.dto;

import java.util.UUID;

/**
 * Unité « gramme » désignée ({@code null} tant qu'aucune) et version du paramètre, aussi rendue en {@code ETag} : le client la renvoie
 * en {@code If-Match} à la désignation (ADR 0040).
 */
public record ParametresNutritionReponse(UUID uniteMasseId, long version) {
}
