package ca.vinaitsolution.vinafoodservice.integration.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Envoi comptable inconnu ou d'un autre tenant (VF-27) : 404. */
public class EnvoiComptableIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "integration.comptable.envoi-introuvable";

    public EnvoiComptableIntrouvable() {
        super(CODE);
    }
}
