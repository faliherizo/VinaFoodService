package ca.vinaitsolution.vinafoodservice.menu.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Un cycle sans aucun repas composé ne se soumet pas à la validation : 409. */
public class CycleVide extends ConflitMetier {

    public static final String CODE = "menu.cycle.vide";

    public CycleVide() {
        super(CODE);
    }
}
