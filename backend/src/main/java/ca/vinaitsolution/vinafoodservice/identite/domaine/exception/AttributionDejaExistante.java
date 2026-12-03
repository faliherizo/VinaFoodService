package ca.vinaitsolution.vinafoodservice.identite.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Ce rôle est déjà attribué à l'utilisateur avec cette portée. */
public class AttributionDejaExistante extends ConflitMetier {

    public static final String CODE = "identite.attribution.deja-existante";

    public AttributionDejaExistante() {
        super(CODE);
    }
}
