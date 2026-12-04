package ca.vinaitsolution.vinafoodservice.tarification.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Aucune ligne de ce numéro dans la liste : 404. */
public class LignePrixIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "tarification.ligne.introuvable";

    public LignePrixIntrouvable() {
        super(CODE);
    }
}
