package ca.vinaitsolution.vinafoodservice.menu.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** L'état du cycle n'admet pas cette transition (soumettre un cycle approuvé, approuver un brouillon…) : 409 (ADR 0120). */
public class TransitionInvalide extends ConflitMetier {

    public static final String CODE = "menu.cycle.transition-invalide";

    public TransitionInvalide() {
        super(CODE);
    }
}
