package ca.vinaitsolution.vinafoodservice.identite.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/**
 * Aucune plage interne de ce tenant ne porte cet identifiant.
 */
public class PlageIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "identite.reseau.plage-introuvable";

    public PlageIntrouvable() {
        super(CODE);
    }
}
