package ca.vinaitsolution.vinafoodservice.locataire.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Aucune taxe ne porte cet identifiant. */
public class TaxeIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "locataire.taxe.introuvable";

    public TaxeIntrouvable() {
        super(CODE);
    }
}
