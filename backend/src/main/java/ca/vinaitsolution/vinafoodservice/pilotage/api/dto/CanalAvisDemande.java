package ca.vinaitsolution.vinafoodservice.pilotage.api.dto;

/**
 * Choix du canal de mes avis (VF-59) : {@code courriel} vrai exige {@code consentement} vrai (case cochée par la personne) ;
 * {@code courriel} faux retire le consentement. Langue {@code fr-CA} (défaut) ou {@code en-CA}.
 */
public record CanalAvisDemande(Boolean courriel, Boolean consentement, String langue) {
}
