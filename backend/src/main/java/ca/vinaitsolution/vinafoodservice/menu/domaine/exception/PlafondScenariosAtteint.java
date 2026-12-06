package ca.vinaitsolution.vinafoodservice.menu.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Le cycle a déjà le nombre maximal de scénarios enregistrés : 409. */
public class PlafondScenariosAtteint extends ConflitMetier {

    public static final String CODE = "menu.simulation.plafond-atteint";

    public PlafondScenariosAtteint() {
        super(CODE);
    }
}
