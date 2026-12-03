package ca.vinaitsolution.vinafoodservice.locataire.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;

/** On ne détruit qu'un tenant suspendu. */
public class LocataireNonSuspendu extends RegleMetierViolee {

    public static final String CODE = "locataire.non-suspendu";

    public LocataireNonSuspendu() {
        super(CODE);
    }
}
