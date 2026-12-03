package ca.vinaitsolution.vinafoodservice.identite.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;

/** Un utilisateur désactivé ne se désactive pas une seconde fois. */
public class UtilisateurDejaDesactive extends RegleMetierViolee {

    public static final String CODE = "identite.utilisateur.deja-desactive";

    public UtilisateurDejaDesactive() {
        super(CODE);
    }
}
