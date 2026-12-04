package ca.vinaitsolution.vinafoodservice.recette.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** La recette n'a pas de brouillon à modifier ou à activer : 409. */
public class BrouillonAbsent extends ConflitMetier {

    public static final String CODE = "recette.brouillon.absent";

    public BrouillonAbsent() {
        super(CODE);
    }
}
