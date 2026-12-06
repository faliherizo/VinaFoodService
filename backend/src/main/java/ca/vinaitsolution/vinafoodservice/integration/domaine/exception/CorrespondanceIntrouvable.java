package ca.vinaitsolution.vinafoodservice.integration.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Correspondance inconnue pour ce type et ce code (VF-27) : 404. */
public class CorrespondanceIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "integration.comptable.correspondance-introuvable";

    public CorrespondanceIntrouvable() {
        super(CODE);
    }
}
