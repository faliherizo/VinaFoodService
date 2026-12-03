package ca.vinaitsolution.vinafoodservice.commun.domaine.exception;

import java.time.Duration;

/** Trop de demandes de la même origine dans la fenêtre : 429, avec le délai avant reprise. */
public class DebitDepasse extends RefusTemporaire {

    public DebitDepasse(String code, Duration reessayerDans) {
        super(code, reessayerDans);
    }
}
