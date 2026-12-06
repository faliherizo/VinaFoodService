package ca.vinaitsolution.vinafoodservice.integration.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Avis de livraison inconnu, d'un autre tenant ou d'un site hors de la portée : 404. */
public class AvisIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "integration.echanges.avis-introuvable";

    public AvisIntrouvable() {
        super(CODE);
    }
}
