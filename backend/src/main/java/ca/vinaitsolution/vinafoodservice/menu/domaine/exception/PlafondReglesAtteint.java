package ca.vinaitsolution.vinafoodservice.menu.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Le tenant a déjà le nombre maximal de règles de composition (une règle se désactive, elle ne se supprime pas) : 409. */
public class PlafondReglesAtteint extends ConflitMetier {

    public static final String CODE = "menu.regle.plafond-atteint";

    public PlafondReglesAtteint() {
        super(CODE);
    }
}
