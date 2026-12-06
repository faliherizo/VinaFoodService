package ca.vinaitsolution.vinafoodservice.traiteur.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Site absent, d'un autre tenant ou hors de la portée de l'utilisateur : 404, sans distinction. */
public class SiteIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "traiteur.site.introuvable";

    public SiteIntrouvable() {
        super(CODE);
    }
}
