package ca.vinaitsolution.vinafoodservice.integration.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Chargement comptable inconnu ou d'un autre tenant (VF-27) : 404. */
public class ChargementComptableIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "integration.comptable.chargement-introuvable";

    public ChargementComptableIntrouvable() {
        super(CODE);
    }
}
