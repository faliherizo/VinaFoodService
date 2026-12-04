package ca.vinaitsolution.vinafoodservice.prevision.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Nom de contingent déjà pris dans le tenant. */
public class NomContingentDejaUtilise extends ConflitMetier {

    public static final String CODE = "prevision.contingent.nom-deja-utilise";

    public NomContingentDejaUtilise() {
        super(CODE);
    }
}
