package ca.vinaitsolution.vinafoodservice.organisation.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Affectation inconnue du partenaire visé (ou du tenant). */
public class AffectationIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "organisation.affectation.introuvable";

    public AffectationIntrouvable() {
        super(CODE);
    }
}
