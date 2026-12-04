package ca.vinaitsolution.vinafoodservice.organisation.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Le prestataire est déjà affecté à ce site pendant une partie de la période demandée. */
public class AffectationChevauchante extends ConflitMetier {

    public static final String CODE = "organisation.affectation.chevauchement";

    public AffectationChevauchante() {
        super(CODE);
    }
}
