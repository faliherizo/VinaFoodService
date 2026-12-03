package ca.vinaitsolution.vinafoodservice.identite.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Cette identité externe a déjà un compte dans le tenant. */
public class IdentiteDejaRattachee extends ConflitMetier {

    public static final String CODE = "identite.externe.deja-rattachee";

    public IdentiteDejaRattachee() {
        super(CODE);
    }
}
