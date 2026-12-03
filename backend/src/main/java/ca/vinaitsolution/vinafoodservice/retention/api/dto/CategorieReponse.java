package ca.vinaitsolution.vinafoodservice.retention.api.dto;

/** Catégorie, sa famille (protégée : toujours archivée, disposition approuvée) et les bornes de sa durée active, en jours. */
public record CategorieReponse(String nom, String famille, boolean estProtegee, int minimum, int maximum) {
}
