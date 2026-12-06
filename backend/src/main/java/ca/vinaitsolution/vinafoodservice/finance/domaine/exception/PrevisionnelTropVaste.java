package ca.vinaitsolution.vinafoodservice.finance.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;

/** Le prévisionnel de tous les sites se calcule pour au plus 20 sites d'un trait : 422 ; choisir un site. */
public class PrevisionnelTropVaste extends RegleMetierViolee {

    public static final String CODE = "finance.previsionnel.trop-de-sites";

    public PrevisionnelTropVaste() {
        super(CODE);
    }
}
