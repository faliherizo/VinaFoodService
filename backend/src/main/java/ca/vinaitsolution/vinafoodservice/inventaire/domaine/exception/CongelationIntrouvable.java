package ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Inscription de congélation inconnue, d'un autre tenant ou d'un site hors de la portée : 404, sans distinction. */
public class CongelationIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "inventaire.congelation.introuvable";

    public CongelationIntrouvable() {
        super(CODE);
    }
}
