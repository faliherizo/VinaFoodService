package ca.vinaitsolution.vinafoodservice.menu.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Scénario inconnu, d'un autre cycle ou d'un autre tenant : 404, sans distinction. */
public class ScenarioIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "menu.simulation.introuvable";

    public ScenarioIntrouvable() {
        super(CODE);
    }
}
