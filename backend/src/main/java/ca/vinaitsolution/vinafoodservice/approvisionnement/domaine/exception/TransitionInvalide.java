package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Changement d'état que la commande ne permet pas dans son état courant : 409. */
public class TransitionInvalide extends ConflitMetier {

    public static final String CODE = "approvisionnement.commande.transition-invalide";

    public TransitionInvalide() {
        super(CODE);
    }
}
