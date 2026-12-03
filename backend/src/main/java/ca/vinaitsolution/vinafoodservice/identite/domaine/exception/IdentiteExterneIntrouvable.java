package ca.vinaitsolution.vinafoodservice.identite.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Aucun rattachement de ce compte ne porte cet identifiant. */
public class IdentiteExterneIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "identite.externe.introuvable";

    public IdentiteExterneIntrouvable() {
        super(CODE);
    }
}
