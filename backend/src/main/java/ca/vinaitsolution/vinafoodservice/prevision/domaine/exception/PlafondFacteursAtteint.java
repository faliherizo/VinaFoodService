package ca.vinaitsolution.vinafoodservice.prevision.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Le tenant a atteint le plafond de facteurs déclarés : il retire d'abord des facteurs échus. */
public class PlafondFacteursAtteint extends ConflitMetier {

    public static final String CODE = "prevision.facteur.plafond-atteint";

    public PlafondFacteursAtteint() {
        super(CODE);
    }
}
