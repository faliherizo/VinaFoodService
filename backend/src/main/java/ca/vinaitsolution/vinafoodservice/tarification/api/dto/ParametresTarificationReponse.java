package ca.vinaitsolution.vinafoodservice.tarification.api.dto;

/** Seuil de variation (en %) au-delà duquel un nouveau prix attend l'examen, et la version des paramètres. */
public record ParametresTarificationReponse(int seuilVariation, long version) {
}
