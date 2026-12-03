package ca.vinaitsolution.vinafoodservice.identite.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/**
 * Aucun rôle de ce tenant ne porte cet identifiant.
 */
public class RoleIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "identite.role.introuvable";

    public RoleIntrouvable() {
        super(CODE);
    }
}
