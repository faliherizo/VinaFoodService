package ca.vinaitsolution.vinafoodservice.locataire.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Aucune demande de destruction pour ce tenant. */
public class DestructionIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "locataire.destruction-introuvable";

    public DestructionIntrouvable() {
        super(CODE);
    }
}
