package ca.vinaitsolution.vinafoodservice.incident.application.vue;

/** Facteurs publiés d'une détection (ADR 0104, ADR 0196) : nombre constaté, seuil et fenêtre appliqués. */
public record FacteursVue(long nombre, int seuil, long fenetreMinutes) {
}
