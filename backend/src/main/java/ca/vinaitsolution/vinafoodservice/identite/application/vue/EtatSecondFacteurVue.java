package ca.vinaitsolution.vinafoodservice.identite.application.vue;


/** Second facteur de la personne : actif ou non, et codes de secours restants. */
public record EtatSecondFacteurVue(boolean estActif, long codesSecoursRestants) {
}
