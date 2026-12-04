package ca.vinaitsolution.vinafoodservice.recette.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Recette absente ou d'un autre tenant : 404, sans distinction. */
public class RecetteIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "recette.recette.introuvable";

    public RecetteIntrouvable() {
        super(CODE);
    }
}
