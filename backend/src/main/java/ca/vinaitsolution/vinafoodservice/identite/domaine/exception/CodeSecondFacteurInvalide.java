package ca.vinaitsolution.vinafoodservice.identite.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.AuthentificationRefusee;

/**
 * Code du second facteur faux, déjà utilisé, hors de la fenêtre, ou second facteur en délai d'attente : même réponse.
 */
public class CodeSecondFacteurInvalide extends AuthentificationRefusee {

    public static final String CODE = "identite.second-facteur.code-invalide";

    public CodeSecondFacteurInvalide() {
        super(CODE);
    }
}
