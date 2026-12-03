package ca.vinaitsolution.vinafoodservice.identite.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;

/**
 * Premier code de l'enrôlement faux : le second facteur reste en attente.
 */
public class CodeEnrolementInvalide extends RegleMetierViolee {

    public static final String CODE = "identite.second-facteur.code-invalide";

    public CodeEnrolementInvalide() {
        super(CODE);
    }
}
