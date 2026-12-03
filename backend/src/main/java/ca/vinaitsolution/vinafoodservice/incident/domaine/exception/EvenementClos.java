package ca.vinaitsolution.vinafoodservice.incident.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;

/** Un événement clos par son rapport post-événement ne se modifie plus. */
public class EvenementClos extends RegleMetierViolee {

    public static final String CODE = "incident.evenement-clos";

    public EvenementClos() {
        super(CODE);
    }
}
