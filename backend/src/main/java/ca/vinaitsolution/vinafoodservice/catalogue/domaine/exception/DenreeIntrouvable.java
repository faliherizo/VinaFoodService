package ca.vinaitsolution.vinafoodservice.catalogue.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Denrée absente ou d'un autre tenant : 404, sans distinction. */
public class DenreeIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "catalogue.denree.introuvable";

    public DenreeIntrouvable() {
        super(CODE);
    }
}
