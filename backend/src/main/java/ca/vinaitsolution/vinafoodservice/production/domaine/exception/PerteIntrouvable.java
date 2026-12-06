package ca.vinaitsolution.vinafoodservice.production.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Perte absente, d'un autre tenant ou d'un site hors de la portée de l'utilisateur : 404, sans distinction. */
public class PerteIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "production.perte.introuvable";

    public PerteIntrouvable() {
        super(CODE);
    }
}
