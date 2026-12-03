package ca.vinaitsolution.vinafoodservice.identite.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Ouvrir un compte local exige que le tenant ait activé la connexion locale (VM-02, CA-8). */
public class ConnexionLocaleInactive extends ConflitMetier {

    public static final String CODE = "identite.connexion-locale.inactive";

    public ConnexionLocaleInactive() {
        super(CODE);
    }
}
