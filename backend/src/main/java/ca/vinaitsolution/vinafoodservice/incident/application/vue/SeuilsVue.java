package ca.vinaitsolution.vinafoodservice.incident.application.vue;

/** Seuils appliqués au tenant, en minutes pour la fenêtre, et s'ils sont ceux de la plateforme (aucun choix du tenant). */
public record SeuilsVue(int seuil, long fenetreMinutes, boolean estParDefaut) {
}
