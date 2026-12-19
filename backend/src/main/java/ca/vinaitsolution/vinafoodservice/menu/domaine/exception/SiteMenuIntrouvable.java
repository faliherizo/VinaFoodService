package ca.vinaitsolution.vinafoodservice.menu.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Site inconnu, fermé, hors de la portée ou d'un autre tenant : 404, sans rien révéler de son existence (VF-42). */
public class SiteMenuIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "menu.site.introuvable";

    public SiteMenuIntrouvable() {
        super(CODE);
    }
}
