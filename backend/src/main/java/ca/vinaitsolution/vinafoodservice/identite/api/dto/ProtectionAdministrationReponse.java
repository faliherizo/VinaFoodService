package ca.vinaitsolution.vinafoodservice.identite.api.dto;

/** Protection de l'administration du tenant. */
public record ProtectionAdministrationReponse(boolean secondFacteurExige, String preuve) {
}
