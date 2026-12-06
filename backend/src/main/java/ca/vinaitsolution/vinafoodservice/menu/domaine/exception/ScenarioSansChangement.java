package ca.vinaitsolution.vinafoodservice.menu.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Le scénario ne remplace aucun mets du cycle tel qu'il est : rien à appliquer (409, ADR 0151). */
public class ScenarioSansChangement extends ConflitMetier {

    public static final String CODE = "menu.simulation.sans-changement";

    public ScenarioSansChangement() {
        super(CODE);
    }
}
