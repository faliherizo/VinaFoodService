package ca.vinaitsolution.vinafoodservice.organisation.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;

/** L'opération exige une installation ouverte. */
public class InstallationFermee extends RegleMetierViolee {

    public static final String CODE = "organisation.installation.fermee";

    public InstallationFermee() {
        super(CODE);
    }
}
