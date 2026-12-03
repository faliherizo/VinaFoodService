package ca.vinaitsolution.vinafoodservice.identite.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/**
 * Cet utilisateur n'a pas de second facteur.
 */
public class SecondFacteurIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "identite.second-facteur.introuvable";

    public SecondFacteurIntrouvable() {
        super(CODE);
    }
}
