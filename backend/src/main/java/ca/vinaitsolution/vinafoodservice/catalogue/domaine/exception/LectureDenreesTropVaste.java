package ca.vinaitsolution.vinafoodservice.catalogue.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;

/**
 * Une lecture du répertoire des denrées dépasse sa borne (ressources bornées) : 422. Elle échoue plutôt que de tronquer, car une
 * liste d'exclusion tronquée laisserait passer une recette qui contient l'allergène exclu.
 */
public class LectureDenreesTropVaste extends RegleMetierViolee {

    public static final String CODE = "catalogue.denrees.lecture-trop-vaste";

    public LectureDenreesTropVaste() {
        super(CODE);
    }
}
