package ca.vinaitsolution.vinafoodservice.finance.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Émission, réponse ou règlement que la demande ne permet pas dans son état courant : 409. */
public class TransitionDemandeInvalide extends ConflitMetier {

    public static final String CODE = "finance.demande.transition-invalide";

    public TransitionDemandeInvalide() {
        super(CODE);
    }
}
