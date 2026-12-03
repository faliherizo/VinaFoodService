package ca.vinaitsolution.vinafoodservice.retention.application.vue;

/** Catégorie proposée par la plateforme, sa famille (protégée : toujours archivée, disposition approuvée) et ses bornes en jours. */
public record CategorieVue(String nom, String famille, boolean estProtegee, Bornes bornes) {

    public record Bornes(int minimum, int maximum) {
    }
}
