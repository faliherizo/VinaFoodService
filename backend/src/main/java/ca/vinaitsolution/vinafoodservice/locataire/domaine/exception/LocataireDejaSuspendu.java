package ca.vinaitsolution.vinafoodservice.locataire.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;

/** Un tenant suspendu ne se suspend pas une seconde fois. */
public class LocataireDejaSuspendu extends RegleMetierViolee {

    public static final String CODE = "locataire.deja-suspendu";

    public LocataireDejaSuspendu() {
        super(CODE);
    }
}
