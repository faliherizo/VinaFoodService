package ca.vinaitsolution.vinafoodservice.menu.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Au moins une règle bloquante est violée : le cycle ne se soumet pas ; ses contrôles disent lesquelles et où (409). */
public class CycleNonConforme extends ConflitMetier {

    public static final String CODE = "menu.cycle.non-conforme";

    public CycleNonConforme() {
        super(CODE);
    }
}
