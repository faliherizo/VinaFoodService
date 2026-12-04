package ca.vinaitsolution.vinafoodservice.recette.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** La recette a déjà un brouillon : un seul à la fois (ADR 0113) : 409. */
public class BrouillonDejaOuvert extends ConflitMetier {

    public static final String CODE = "recette.brouillon.deja-ouvert";

    public BrouillonDejaOuvert() {
        super(CODE);
    }
}
