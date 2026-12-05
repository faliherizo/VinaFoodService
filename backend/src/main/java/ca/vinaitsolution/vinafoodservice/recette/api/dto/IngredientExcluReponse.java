package ca.vinaitsolution.vinafoodservice.recette.api.dto;

/** Ingrédient hors de la valeur nutritive : rang, nom de sa denrée et cause ({@code VALEURS_ABSENTES}, {@code MASSE_INCONNUE}). */
public record IngredientExcluReponse(int rang, String nom, String cause) {
}
