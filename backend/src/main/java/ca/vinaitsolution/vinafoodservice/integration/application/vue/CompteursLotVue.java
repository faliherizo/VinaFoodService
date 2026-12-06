package ca.vinaitsolution.vinafoodservice.integration.application.vue;

/** Lignes d'un lot : en tout, à appliquer, déjà présentes, appliquées et rejetées. */
public record CompteursLotVue(int lignes, int aAppliquer, int inchangees, int appliquees, int rejetees) {
}
