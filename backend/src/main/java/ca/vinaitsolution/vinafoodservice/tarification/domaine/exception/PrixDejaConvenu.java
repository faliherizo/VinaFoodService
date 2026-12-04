package ca.vinaitsolution.vinafoodservice.tarification.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** L'article a déjà un prix convenu dans ce contrat (avenant : VF-21) : 409. */
public class PrixDejaConvenu extends ConflitMetier {

    public static final String CODE = "tarification.prix-convenu.deja-convenu";

    public PrixDejaConvenu() {
        super(CODE);
    }
}
