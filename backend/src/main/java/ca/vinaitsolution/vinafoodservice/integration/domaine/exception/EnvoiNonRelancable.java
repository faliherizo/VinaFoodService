package ca.vinaitsolution.vinafoodservice.integration.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Seul un envoi abandonné se relance ; un envoi en attente ou envoyé suit son cours : 409. */
public class EnvoiNonRelancable extends ConflitMetier {

    public static final String CODE = "integration.echanges.envoi-non-relancable";

    public EnvoiNonRelancable() {
        super(CODE);
    }
}
