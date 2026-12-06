package ca.vinaitsolution.vinafoodservice.finance.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Transfert absent, d'un autre tenant, ou dont le site n'est pas dans la portée de la permission demandée : 404, sans distinction. */
public class TransfertIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "finance.transfert.introuvable";

    public TransfertIntrouvable() {
        super(CODE);
    }
}
