package ca.vinaitsolution.vinafoodservice.identite.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;

/** Un groupe provisionné donne au plus 50 rôles. */
public class TropDeRolesGroupe extends RegleMetierViolee {

    public static final String CODE = "identite.scim.trop-de-roles";

    public TropDeRolesGroupe() {
        super(CODE);
    }
}
