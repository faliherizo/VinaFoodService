package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Fournisseur absent ou d'un autre tenant : 404. */
public class FournisseurIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "approvisionnement.fournisseur.introuvable";

    public FournisseurIntrouvable() {
        super(CODE);
    }
}
