package ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Une prise sans aucune ligne comptée ne se termine pas (409). */
public class AucunComptage extends ConflitMetier {

    public static final String CODE = "inventaire.prise.aucun-comptage";

    public AucunComptage() {
        super(CODE);
    }
}
