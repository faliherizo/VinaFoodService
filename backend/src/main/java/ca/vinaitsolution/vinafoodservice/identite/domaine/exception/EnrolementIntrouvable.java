package ca.vinaitsolution.vinafoodservice.identite.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/**
 * Aucun enrôlement du second facteur en cours pour la personne.
 */
public class EnrolementIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "identite.second-facteur.enrolement-introuvable";

    public EnrolementIntrouvable() {
        super(CODE);
    }
}
