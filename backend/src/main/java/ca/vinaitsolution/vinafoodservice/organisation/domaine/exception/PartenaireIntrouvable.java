package ca.vinaitsolution.vinafoodservice.organisation.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Organisation partenaire inconnue du tenant. */
public class PartenaireIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "organisation.partenaire.introuvable";

    public PartenaireIntrouvable() {
        super(CODE);
    }
}
