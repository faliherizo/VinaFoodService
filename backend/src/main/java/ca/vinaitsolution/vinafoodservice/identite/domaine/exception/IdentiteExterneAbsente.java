package ca.vinaitsolution.vinafoodservice.identite.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;

/** La session ne vient pas du fournisseur d'identité du tenant. */
public class IdentiteExterneAbsente extends RegleMetierViolee {

    public static final String CODE = "identite.externe.absente";

    public IdentiteExterneAbsente() {
        super(CODE);
    }
}
