package ca.vinaitsolution.vinafoodservice.pilotage.api.dto;

import java.time.Instant;

/**
 * Canal de mes avis d'alertes (VF-59) : mon adresse nominative (nulle si mon compte n'en a pas), le courriel consenti ou non, la date
 * du consentement ou du dernier retrait, la langue du courriel et le plafond quotidien du tenant.
 */
public record CanalAvisReponse(String adresse, boolean courriel, Instant consentiLe, Instant retireLe, String langue,
                               int plafondQuotidien) {

    /** Jamais l'adresse dans une trace. */
    @Override
    public String toString() {
        return "CanalAvisReponse[adresse=***, courriel=" + courriel + "]";
    }
}
