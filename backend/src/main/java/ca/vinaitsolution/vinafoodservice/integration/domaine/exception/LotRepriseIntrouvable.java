package ca.vinaitsolution.vinafoodservice.integration.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Lot de reprise inconnu ou d'un autre tenant : 404. */
public class LotRepriseIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "integration.reprise.lot-introuvable";

    public LotRepriseIntrouvable() {
        super(CODE);
    }
}
