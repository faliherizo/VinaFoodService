package ca.vinaitsolution.vinafoodservice.organisation.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;

/**
 * Une affectation du site commence à la date de fermeture ou après, ou se termine après elle : la fin d'une affectation ne se
 * fixe qu'une fois, la fermeture ne peut donc pas la raccourcir (VF-01d).
 */
public class FermetureRefusee extends RegleMetierViolee {
    public static final String CODE = "organisation.installation.affectations-au-dela";

    public FermetureRefusee() {
        super(CODE);
    }
}
