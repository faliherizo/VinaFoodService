package ca.vinaitsolution.vinafoodservice.prevision.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Facteur absent, d'un autre tenant ou d'un site hors portée : 404, sans distinction. */
public class FacteurIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "prevision.facteur.introuvable";

    public FacteurIntrouvable() {
        super(CODE);
    }
}
