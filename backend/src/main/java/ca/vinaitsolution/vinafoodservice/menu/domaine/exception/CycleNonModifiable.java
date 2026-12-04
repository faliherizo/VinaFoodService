package ca.vinaitsolution.vinafoodservice.menu.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Le cycle n'est plus en brouillon : il ne se modifie plus (VF-07b, CA-9). */
public class CycleNonModifiable extends ConflitMetier {

    public static final String CODE = "menu.cycle.non-modifiable";

    public CycleNonModifiable() {
        super(CODE);
    }
}
