package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Photo absente, d'une autre commande, d'un autre tenant ou hors portée : 404, sans distinction (VF-91). */
public class PhotoIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "approvisionnement.reception.photo-introuvable";

    public PhotoIntrouvable() {
        super(CODE);
    }
}
