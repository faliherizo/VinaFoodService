package ca.vinaitsolution.vinafoodservice.cout.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Site hors de la portée de lecture des coûts, inconnu ou d'un autre tenant : 404, sans distinction (ADR 0101). */
public class SiteCoutIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "cout.site.introuvable";

    public SiteCoutIntrouvable() {
        super(CODE);
    }
}
