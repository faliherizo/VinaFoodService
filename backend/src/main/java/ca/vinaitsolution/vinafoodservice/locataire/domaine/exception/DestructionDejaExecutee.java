package ca.vinaitsolution.vinafoodservice.locataire.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;

/** La destruction de ce tenant est déjà exécutée. */
public class DestructionDejaExecutee extends RegleMetierViolee {

    public static final String CODE = "locataire.destruction-deja-executee";

    public DestructionDejaExecutee() {
        super(CODE);
    }
}
