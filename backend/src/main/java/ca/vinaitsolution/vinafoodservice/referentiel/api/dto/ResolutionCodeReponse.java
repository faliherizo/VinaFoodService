package ca.vinaitsolution.vinafoodservice.referentiel.api.dto;


/** Résultat d'une traduction : {@code valeur} est absente (null) quand le code n'a pas de correspondance. */
public record ResolutionCodeReponse(boolean estResolu, ValeurCatalogueReponse valeur) {
}
