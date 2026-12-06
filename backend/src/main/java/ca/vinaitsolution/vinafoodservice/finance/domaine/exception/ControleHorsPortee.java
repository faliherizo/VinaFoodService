package ca.vinaitsolution.vinafoodservice.finance.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.AccesInterdit;

/** La permission détenue ne vaut ni sur le tenant, ni pour un fournisseur rattaché, ni sur un site (échec fermé, ADR 0101) : 403. */
public class ControleHorsPortee extends AccesInterdit {

    public static final String CODE = "finance.controle.hors-portee";

    public ControleHorsPortee() {
        super(CODE);
    }
}
