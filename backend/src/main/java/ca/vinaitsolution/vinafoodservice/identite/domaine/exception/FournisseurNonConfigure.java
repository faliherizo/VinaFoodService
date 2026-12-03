package ca.vinaitsolution.vinafoodservice.identite.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;

/** Le tenant n'a pas de fournisseur d'identité actif. */
public class FournisseurNonConfigure extends RegleMetierViolee {

    public static final String CODE = "identite.externe.fournisseur-absent";

    public FournisseurNonConfigure() {
        super(CODE);
    }
}
