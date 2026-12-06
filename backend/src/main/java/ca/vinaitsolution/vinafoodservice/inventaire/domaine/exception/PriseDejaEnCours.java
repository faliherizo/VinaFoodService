package ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Une seule prise d'inventaire est en cours à la fois par site (409). */
public class PriseDejaEnCours extends ConflitMetier {

    public static final String CODE = "inventaire.prise.deja-en-cours";

    public PriseDejaEnCours() {
        super(CODE);
    }
}
