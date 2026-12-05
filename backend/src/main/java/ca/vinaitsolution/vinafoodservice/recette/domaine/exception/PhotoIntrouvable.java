package ca.vinaitsolution.vinafoodservice.recette.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Photographie absente de la recette, ou d'un autre tenant : 404, sans distinction. */
public class PhotoIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "recette.photo.introuvable";

    public PhotoIntrouvable() {
        super(CODE);
    }
}
