package ca.vinaitsolution.vinafoodservice.integration.api.dto;

/** Ligne d'un chargement comptable mise en quarantaine (VF-27) : rang, référence du document et motif (code à traduire). */
public record LigneRejeteeComptableReponse(int rang, String reference, String motif) {
}
