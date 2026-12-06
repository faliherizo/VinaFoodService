package ca.vinaitsolution.vinafoodservice.integration.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;

/** Le connecteur est inactif ou n'assure pas cet échange : 422. */
public class CapaciteNonOfferte extends RegleMetierViolee {

    public static final String CODE = "integration.echanges.capacite-non-offerte";

    public CapaciteNonOfferte() {
        super(CODE);
    }
}
