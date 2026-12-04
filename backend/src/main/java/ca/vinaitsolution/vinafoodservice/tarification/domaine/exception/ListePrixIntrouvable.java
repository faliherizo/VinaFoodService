package ca.vinaitsolution.vinafoodservice.tarification.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Liste de prix inconnue ou d'un autre tenant : 404. */
public class ListePrixIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "tarification.liste.introuvable";

    public ListePrixIntrouvable() {
        super(CODE);
    }
}
