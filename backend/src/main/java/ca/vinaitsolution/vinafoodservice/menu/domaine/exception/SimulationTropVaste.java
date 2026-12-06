package ca.vinaitsolution.vinafoodservice.menu.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;

/** Simulation au-delà de ses bornes (mets du cycle et proposés, denrées) : 422, jamais un calcul partiel (ADR 0151). */
public class SimulationTropVaste extends RegleMetierViolee {

    public static final String CODE = "menu.simulation.trop-vaste";

    public SimulationTropVaste() {
        super(CODE);
    }
}
