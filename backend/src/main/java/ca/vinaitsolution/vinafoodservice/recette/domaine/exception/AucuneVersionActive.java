package ca.vinaitsolution.vinafoodservice.recette.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Une nouvelle version copie la version active ; la recette n'en a pas : 409. */
public class AucuneVersionActive extends ConflitMetier {

    public static final String CODE = "recette.version.aucune-active";

    public AucuneVersionActive() {
        super(CODE);
    }
}
