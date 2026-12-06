package ca.vinaitsolution.vinafoodservice.integration.application.port;

import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.Connecteur;

/**
 * Authenticité d'un avis (OWASP API2, ADR 0158) : HMAC-SHA256 de {@code horodatage + "." + corps} par le secret du connecteur, lu au
 * coffre ; comparaison en temps constant. Faux si le secret manque.
 */
public interface SignaturesAvis {

    boolean estAuthentique(Connecteur connecteur, String horodatage, String signature, byte[] corps);
}
