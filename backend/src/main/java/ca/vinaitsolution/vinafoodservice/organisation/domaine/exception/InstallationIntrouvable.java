package ca.vinaitsolution.vinafoodservice.organisation.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

public class InstallationIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "organisation.installation.introuvable";

    public InstallationIntrouvable() {
        super(CODE);
    }
}
