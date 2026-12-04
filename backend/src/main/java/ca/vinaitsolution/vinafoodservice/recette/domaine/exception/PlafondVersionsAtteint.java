package ca.vinaitsolution.vinafoodservice.recette.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** La recette a déjà le nombre maximal de versions : 409. */
public class PlafondVersionsAtteint extends ConflitMetier {

    public static final String CODE = "recette.version.plafond-atteint";

    public PlafondVersionsAtteint() {
        super(CODE);
    }
}
