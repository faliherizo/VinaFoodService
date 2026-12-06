package ca.vinaitsolution.vinafoodservice.traiteur.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** L'état de la demande n'admet pas cette transition (déjà décidée, servie, annulée…) : 409. */
public class TransitionInvalide extends ConflitMetier {

    public static final String CODE = "traiteur.demande.transition-invalide";

    public TransitionInvalide() {
        super(CODE);
    }
}
