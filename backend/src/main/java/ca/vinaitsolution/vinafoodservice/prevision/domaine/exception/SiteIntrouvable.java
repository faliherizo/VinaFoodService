package ca.vinaitsolution.vinafoodservice.prevision.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Site absent, d'un autre tenant ou hors de la portée de l'utilisateur : 404, sans distinction. */
public class SiteIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "prevision.site.introuvable";

    public SiteIntrouvable() {
        super(CODE);
    }
}
