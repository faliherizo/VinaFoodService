package ca.vinaitsolution.vinafoodservice.recette.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.AccesInterdit;

/** La permission ne vaut sur aucun site, ou l'approbation n'est pas accordée sur tout le tenant (ADR 0107) : 403, échec fermé. */
public class RecetteHorsPortee extends AccesInterdit {

    public static final String CODE = "recette.portee.refusee";

    public RecetteHorsPortee() {
        super(CODE);
    }
}
