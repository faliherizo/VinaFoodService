package ca.vinaitsolution.vinafoodservice.identite.application.vue;

/** Délai d'inactivité du tenant, en minutes ; durée absolue propre au tenant, absente s'il s'en remet à la plateforme. */
public record ParametresSessionVue(int inactiviteMinutes, Integer dureeAbsolueMinutes) {
}
