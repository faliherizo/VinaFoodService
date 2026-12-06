package ca.vinaitsolution.vinafoodservice.synchronisation.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Site inconnu, d'un autre tenant ou hors de la portée de la personne : 404, sans distinction. */
public class SiteSynchronisationIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "synchronisation.site.introuvable";

    public SiteSynchronisationIntrouvable() {
        super(CODE);
    }
}
