package ca.vinaitsolution.vinafoodservice.finance.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Site absent du tenant ou hors de la portée de la permission demandée (ADR 0101) : 404, sans distinction. */
public class SiteIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "finance.site.introuvable";

    public SiteIntrouvable() {
        super(CODE);
    }
}
