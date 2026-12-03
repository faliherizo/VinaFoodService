package ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;

/** Une valeur suspendue ne se suspend pas une seconde fois. */
public class ValeurDejaSuspendue extends RegleMetierViolee {

    public static final String CODE = "referentiel.valeur.deja-suspendue";

    public ValeurDejaSuspendue() {
        super(CODE);
    }
}
