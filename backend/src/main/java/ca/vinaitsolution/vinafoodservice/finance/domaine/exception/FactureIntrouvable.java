package ca.vinaitsolution.vinafoodservice.finance.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Facture absente, d'un autre tenant, ou hors de la portée de la permission demandée : 404, sans distinction. */
public class FactureIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "finance.facture.introuvable";

    public FactureIntrouvable() {
        super(CODE);
    }
}
