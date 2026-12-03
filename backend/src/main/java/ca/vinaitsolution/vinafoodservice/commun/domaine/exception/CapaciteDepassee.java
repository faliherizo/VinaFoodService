package ca.vinaitsolution.vinafoodservice.commun.domaine.exception;

import java.time.Duration;

/** Ressource coûteuse saturée (calculs simultanés bornés) : 503, avec le délai avant reprise. */
public class CapaciteDepassee extends RefusTemporaire {

    public CapaciteDepassee(String code, Duration reessayerDans) {
        super(code, reessayerDans);
    }
}
