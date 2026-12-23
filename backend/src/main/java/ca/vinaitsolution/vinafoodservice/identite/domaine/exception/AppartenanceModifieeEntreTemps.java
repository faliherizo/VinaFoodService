package ca.vinaitsolution.vinafoodservice.identite.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** La période d'appartenance en cours a changé depuis sa lecture (deux changements simultanés, ADR 0201) : à reprendre. */
public class AppartenanceModifieeEntreTemps extends ConflitMetier {

    public static final String CODE = "identite.appartenance.modifiee";

    public AppartenanceModifieeEntreTemps() {
        super(CODE);
    }
}
