package ca.vinaitsolution.vinafoodservice.prevision.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/**
 * Le tenant a atteint le plafond de contingents : la liste des contingents est un référentiel borné, et un contingent créé
 * au-delà disparaîtrait des lectures (et du calage des cycles) sans bruit.
 */
public class PlafondContingentsAtteint extends ConflitMetier {

    public static final String CODE = "prevision.contingent.plafond-atteint";

    public PlafondContingentsAtteint() {
        super(CODE);
    }
}
