package ca.vinaitsolution.vinafoodservice.integration.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;

/** Le connecteur financier est inactif ou n'assure pas cet échange (VF-27) : 422. */
public class CapaciteComptableNonOfferte extends RegleMetierViolee {

    public static final String CODE = "integration.comptable.capacite-non-offerte";

    public CapaciteComptableNonOfferte() {
        super(CODE);
    }
}
