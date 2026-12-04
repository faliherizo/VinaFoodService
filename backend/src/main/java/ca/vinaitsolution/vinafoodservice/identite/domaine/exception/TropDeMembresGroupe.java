package ca.vinaitsolution.vinafoodservice.identite.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;

/** Un groupe provisionné compte au plus 10 000 membres (recalcul synchrone des rôles, ADR 0111). */
public class TropDeMembresGroupe extends RegleMetierViolee {

    public static final String CODE = "identite.scim.trop-de-membres";

    public TropDeMembresGroupe() {
        super(CODE);
    }
}
