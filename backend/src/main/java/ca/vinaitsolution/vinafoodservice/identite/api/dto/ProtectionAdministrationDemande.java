package ca.vinaitsolution.vinafoodservice.identite.api.dto;

/** Protection de l'administration : second facteur exigé et preuve attendue du fournisseur fédéré. */
public record ProtectionAdministrationDemande(boolean secondFacteurExige, String preuve) {
}
