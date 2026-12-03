package ca.vinaitsolution.vinafoodservice.audit.api.dto;

/** Vérification de la chaîne (CA-4) : intègre ou premier rang altéré. */
public record VerificationChaineReponse(boolean estIntegre, long entrees, Long premierRangAltere) {
}
