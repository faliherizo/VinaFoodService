package ca.vinaitsolution.vinafoodservice.locataire.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Aucune préfacture ne porte cet identifiant. */
public class PrefactureIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "locataire.prefacture.introuvable";

    public PrefactureIntrouvable() {
        super(CODE);
    }
}
