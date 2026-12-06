package ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Prise d'inventaire inconnue, d'un autre tenant ou d'un site hors de la portée : 404, sans distinction. */
public class PriseIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "inventaire.prise.introuvable";

    public PriseIntrouvable() {
        super(CODE);
    }
}
