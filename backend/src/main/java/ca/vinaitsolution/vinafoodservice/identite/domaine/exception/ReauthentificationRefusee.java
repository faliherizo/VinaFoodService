package ca.vinaitsolution.vinafoodservice.identite.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.AccesInterdit;

/**
 * Mot de passe ressaisi refusé (ASVS V3.7.1, ADR 0045) : le geste sensible n'a pas lieu. La session reste ouverte ; le refus est
 * inscrit au journal des accès.
 */
public class ReauthentificationRefusee extends AccesInterdit {

    public static final String CODE = "identite.second-facteur.reauthentification-refusee";

    public ReauthentificationRefusee() {
        super(CODE);
    }
}
