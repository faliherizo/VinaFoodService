package ca.vinaitsolution.vinafoodservice.identite.api.dto;

/** Second facteur de la personne connectée. */
public record EtatSecondFacteurReponse(boolean estActif, long codesSecoursRestants) {
}
