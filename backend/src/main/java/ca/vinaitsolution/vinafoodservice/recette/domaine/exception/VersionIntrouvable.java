package ca.vinaitsolution.vinafoodservice.recette.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Numéro de version absent de la recette : 404. */
public class VersionIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "recette.version.introuvable";

    public VersionIntrouvable() {
        super(CODE);
    }
}
