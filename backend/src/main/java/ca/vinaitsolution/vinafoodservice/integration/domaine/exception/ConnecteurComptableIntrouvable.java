package ca.vinaitsolution.vinafoodservice.integration.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Le tenant n'a pas de connecteur financier réglé (VF-27) : 404. */
public class ConnecteurComptableIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "integration.comptable.connecteur-introuvable";

    public ConnecteurComptableIntrouvable() {
        super(CODE);
    }
}
