package ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

public class TypeIdentifiantIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "referentiel.type-identifiant.introuvable";

    public TypeIdentifiantIntrouvable() {
        super(CODE);
    }
}
