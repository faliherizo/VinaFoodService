package ca.vinaitsolution.vinafoodservice.locataire.api.dto;

/** Motif (10 à 500 caractères) et code du tenant saisi en confirmation. */
public record DestructionDemande(String motif, String codeConfirmation) {
}
