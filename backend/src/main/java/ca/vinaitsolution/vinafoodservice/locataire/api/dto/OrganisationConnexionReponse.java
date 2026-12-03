package ca.vinaitsolution.vinafoodservice.locataire.api.dto;

/** Organisation dont on connaît le code et fournisseur d'identité vers lequel rediriger. */
public record OrganisationConnexionReponse(String code, String nom, String emetteur, String clientId, String etendue) {
}
