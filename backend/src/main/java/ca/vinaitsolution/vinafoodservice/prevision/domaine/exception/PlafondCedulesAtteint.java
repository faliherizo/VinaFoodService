package ca.vinaitsolution.vinafoodservice.prevision.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/**
 * Le tenant a atteint le plafond de cédules : les lectures de cédules sont bornées, et une cédule créée au-delà serait ignorée
 * par la présence des contingents et par le calage des cycles.
 */
public class PlafondCedulesAtteint extends ConflitMetier {

    public static final String CODE = "prevision.cedule.plafond-atteint";

    public PlafondCedulesAtteint() {
        super(CODE);
    }
}
