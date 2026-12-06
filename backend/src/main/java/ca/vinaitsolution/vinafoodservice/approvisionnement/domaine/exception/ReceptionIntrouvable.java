package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Réception absente (pas encore commencée), d'un autre tenant ou hors de la portée de l'utilisateur : 404, sans distinction. */
public class ReceptionIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "approvisionnement.reception.introuvable";

    public ReceptionIntrouvable() {
        super(CODE);
    }
}
