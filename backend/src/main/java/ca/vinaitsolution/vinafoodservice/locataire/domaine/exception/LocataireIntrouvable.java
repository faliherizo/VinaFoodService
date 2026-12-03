package ca.vinaitsolution.vinafoodservice.locataire.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Aucun tenant inscrit ne porte cet identifiant. */
public class LocataireIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "locataire.introuvable";

    public LocataireIntrouvable() {
        super(CODE);
    }
}
