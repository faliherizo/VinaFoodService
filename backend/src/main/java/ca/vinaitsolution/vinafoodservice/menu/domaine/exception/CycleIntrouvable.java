package ca.vinaitsolution.vinafoodservice.menu.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Cycle absent, d'un autre tenant ou d'un site hors de la portée de l'utilisatrice : 404, sans distinction. */
public class CycleIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "menu.cycle.introuvable";

    public CycleIntrouvable() {
        super(CODE);
    }
}
