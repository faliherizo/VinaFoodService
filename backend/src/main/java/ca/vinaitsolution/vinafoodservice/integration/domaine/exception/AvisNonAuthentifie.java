package ca.vinaitsolution.vinafoodservice.integration.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.AuthentificationRefusee;

/**
 * Avis de livraison refusé à l'entrée (OWASP API2) : tenant inactif, connecteur absent ou sans réception d'avis, horodatage hors de la
 * fenêtre, signature absente ou fausse. Une seule réponse, 401, quel que soit le motif : rien ne renseigne l'émetteur.
 */
public class AvisNonAuthentifie extends AuthentificationRefusee {

    public static final String CODE = "integration.echanges.avis-non-authentifie";

    public AvisNonAuthentifie() {
        super(CODE);
    }
}
