package ca.vinaitsolution.vinafoodservice.integration.domaine.valeur;

/**
 * Envoi des identifiants du client au point de jeton OAuth 2.0 (VF-47, ADR 0175) : en-tête HTTP Basic (H2, défaut) ou corps du
 * formulaire ({@code client_id} et {@code client_secret}, RFC 6749 § 2.3.1).
 */
public enum EnvoiSecret {
    BASIC,
    CORPS
}
