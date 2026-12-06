package ca.vinaitsolution.vinafoodservice.integration.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;

/** Au plus 5 000 correspondances par tenant (VF-27) : 422. */
public class CorrespondancesTropNombreuses extends RegleMetierViolee {

    public static final String CODE = "integration.comptable.correspondances-trop-nombreuses";

    public CorrespondancesTropNombreuses() {
        super(CODE);
    }
}
