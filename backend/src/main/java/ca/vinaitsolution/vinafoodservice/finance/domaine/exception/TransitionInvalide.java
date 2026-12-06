package ca.vinaitsolution.vinafoodservice.finance.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Décision ou réception que le transfert ne permet pas dans son état courant : 409. */
public class TransitionInvalide extends ConflitMetier {

    public static final String CODE = "finance.transfert.transition-invalide";

    public TransitionInvalide() {
        super(CODE);
    }
}
