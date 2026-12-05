package ca.vinaitsolution.vinafoodservice.recette.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;

/** La recette a déjà le nombre maximal de photographies : 422. */
public class PlafondPhotosAtteint extends RegleMetierViolee {

    public static final String CODE = "recette.photo.plafond-atteint";

    public PlafondPhotosAtteint() {
        super(CODE);
    }
}
