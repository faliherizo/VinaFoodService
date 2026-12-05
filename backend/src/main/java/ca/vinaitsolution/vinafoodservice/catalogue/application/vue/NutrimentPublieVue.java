package ca.vinaitsolution.vinafoodservice.catalogue.application.vue;

/** Nutriment du tableau de la valeur nutritive, publié dans l'ordre de l'étiquette avec son unité ({@code KCAL}, {@code G}, {@code MG}). */
public record NutrimentPublieVue(String code, String unite) {
}
