package ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Avis inconnu, d'une autre personne ou d'un autre tenant : 404, sans distinction (VF-50). */
public class AvisAlerteIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "pilotage.avis.introuvable";

    public AvisAlerteIntrouvable() {
        super(CODE);
    }
}
