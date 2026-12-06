package ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Une prise terminée est immuable : on ne la compte plus, on ne la termine pas deux fois (409). */
public class PriseTerminee extends ConflitMetier {

    public static final String CODE = "inventaire.prise.terminee";

    public PriseTerminee() {
        super(CODE);
    }
}
