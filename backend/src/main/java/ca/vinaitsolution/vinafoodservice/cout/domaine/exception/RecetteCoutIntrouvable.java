package ca.vinaitsolution.vinafoodservice.cout.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Recette ou version inconnue, ou d'un autre tenant, dont on demande le coût (VF-88) : 404, sans distinction. */
public class RecetteCoutIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "cout.recette.introuvable";

    public RecetteCoutIntrouvable() {
        super(CODE);
    }
}
