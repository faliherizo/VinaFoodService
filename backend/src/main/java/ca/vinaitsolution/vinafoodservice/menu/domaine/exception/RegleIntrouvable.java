package ca.vinaitsolution.vinafoodservice.menu.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Règle de composition absente ou d'un autre tenant : 404. */
public class RegleIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "menu.regle.introuvable";

    public RegleIntrouvable() {
        super(CODE);
    }
}
