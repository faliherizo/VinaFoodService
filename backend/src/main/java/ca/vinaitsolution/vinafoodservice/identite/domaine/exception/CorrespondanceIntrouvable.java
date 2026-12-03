package ca.vinaitsolution.vinafoodservice.identite.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/**
 * Aucune correspondance de ce tenant ne porte cet identifiant.
 */
public class CorrespondanceIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "identite.annuaire.correspondance-introuvable";

    public CorrespondanceIntrouvable() {
        super(CODE);
    }
}
