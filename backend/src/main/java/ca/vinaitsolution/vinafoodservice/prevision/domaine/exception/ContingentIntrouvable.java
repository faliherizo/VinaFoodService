package ca.vinaitsolution.vinafoodservice.prevision.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Contingent absent ou d'un autre tenant : 404, sans distinction. */
public class ContingentIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "prevision.contingent.introuvable";

    public ContingentIntrouvable() {
        super(CODE);
    }
}
