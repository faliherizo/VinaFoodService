package ca.vinaitsolution.vinafoodservice.integration.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;

/** La correspondance désigne un site ou un fournisseur absent de l'organisation (VF-27) : 422. */
public class ObjetInterneInconnu extends RegleMetierViolee {

    public static final String CODE = "integration.comptable.objet-interne-inconnu";

    public ObjetInterneInconnu() {
        super(CODE);
    }
}
