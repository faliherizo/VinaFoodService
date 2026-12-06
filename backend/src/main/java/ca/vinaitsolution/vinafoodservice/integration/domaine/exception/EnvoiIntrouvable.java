package ca.vinaitsolution.vinafoodservice.integration.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Envoi de bon inconnu ou d'un autre tenant : 404. */
public class EnvoiIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "integration.echanges.envoi-introuvable";

    public EnvoiIntrouvable() {
        super(CODE);
    }
}
