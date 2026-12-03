package ca.vinaitsolution.vinafoodservice.identite.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Aucune attribution de cet utilisateur ne porte cet identifiant. */
public class AttributionIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "identite.attribution.introuvable";

    public AttributionIntrouvable() {
        super(CODE);
    }
}
