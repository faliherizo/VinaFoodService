package ca.vinaitsolution.vinafoodservice.integration.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** L'objet interne a déjà un autre code de même nature : la traduction inverse serait ambiguë (VF-27) : 409. */
public class CorrespondanceEnConflit extends ConflitMetier {

    public static final String CODE = "integration.comptable.correspondance-en-conflit";

    public CorrespondanceEnConflit() {
        super(CODE);
    }
}
