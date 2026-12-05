package ca.vinaitsolution.vinafoodservice.menu.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Le cycle est en validation ou approuvé : ni ses menus ni ses journées d'exception ne se modifient (409, ADR 0120). */
public class CycleNonModifiable extends ConflitMetier {

    public static final String CODE = "menu.cycle.non-modifiable";

    public CycleNonModifiable() {
        super(CODE);
    }
}
