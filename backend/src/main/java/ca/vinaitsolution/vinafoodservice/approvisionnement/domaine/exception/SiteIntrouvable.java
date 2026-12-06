package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Site absent, d'un autre tenant ou hors de la portée de la permission : 404, sans distinction (ADR 0101). */
public class SiteIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "approvisionnement.site.introuvable";

    public SiteIntrouvable() {
        super(CODE);
    }
}
