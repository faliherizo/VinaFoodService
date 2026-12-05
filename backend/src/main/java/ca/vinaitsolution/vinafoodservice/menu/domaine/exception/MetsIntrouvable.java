package ca.vinaitsolution.vinafoodservice.menu.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Recette sans version active, inconnue ou d'un autre tenant : ce n'est pas un mets du bottin (404). */
public class MetsIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "menu.mets.introuvable";

    public MetsIntrouvable() {
        super(CODE);
    }
}
