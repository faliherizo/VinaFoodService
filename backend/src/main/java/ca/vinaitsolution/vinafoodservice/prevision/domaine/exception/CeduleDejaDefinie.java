package ca.vinaitsolution.vinafoodservice.prevision.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Le contingent a déjà une cédule sur ce site à cette première arrivée (VF-07a, CA-3). */
public class CeduleDejaDefinie extends ConflitMetier {

    public static final String CODE = "prevision.cedule.deja-definie";

    public CeduleDejaDefinie() {
        super(CODE);
    }
}
