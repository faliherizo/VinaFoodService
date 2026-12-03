package ca.vinaitsolution.vinafoodservice.configuration.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Aucun formulaire de cet identifiant dans le tenant. */
public class FormulaireIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "configuration.formulaire.introuvable";

    public FormulaireIntrouvable() {
        super(CODE);
    }
}
