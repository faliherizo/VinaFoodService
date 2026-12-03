package ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Aucune correspondance de ce catalogue ne porte cet identifiant. */
public class CorrespondanceIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "referentiel.correspondance.introuvable";

    public CorrespondanceIntrouvable() {
        super(CODE);
    }
}
