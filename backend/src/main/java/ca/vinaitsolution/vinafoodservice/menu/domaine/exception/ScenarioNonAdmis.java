package ca.vinaitsolution.vinafoodservice.menu.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Appliquer le scénario ajouterait une violation bloquante aux règles de composition du tenant : 409 (ADR 0143, 0151). */
public class ScenarioNonAdmis extends ConflitMetier {

    public static final String CODE = "menu.simulation.non-admis";

    public ScenarioNonAdmis() {
        super(CODE);
    }
}
