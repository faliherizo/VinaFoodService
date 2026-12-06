package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;

/** Une commande compte au plus 500 lignes : la période est à réduire (422). */
public class LignesTropNombreuses extends RegleMetierViolee {

    public static final String CODE = "approvisionnement.commande.lignes-trop-nombreuses";

    public LignesTropNombreuses() {
        super(CODE);
    }
}
