package ca.vinaitsolution.vinafoodservice.tarification.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Contrat inconnu ou d'un autre tenant : 404. */
public class ContratIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "tarification.contrat.introuvable";

    public ContratIntrouvable() {
        super(CODE);
    }
}
