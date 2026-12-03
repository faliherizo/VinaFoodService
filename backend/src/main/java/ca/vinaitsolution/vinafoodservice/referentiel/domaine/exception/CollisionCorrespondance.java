package ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Une correspondance est déjà en vigueur pour ce système, ce catalogue et ce code source. */
public class CollisionCorrespondance extends ConflitMetier {

    public static final String CODE = "referentiel.correspondance.collision";

    public CollisionCorrespondance() {
        super(CODE);
    }
}
