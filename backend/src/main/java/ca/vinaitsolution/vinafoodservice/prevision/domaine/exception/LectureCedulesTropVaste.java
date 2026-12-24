package ca.vinaitsolution.vinafoodservice.prevision.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;

/**
 * Lecture des cédules de plus de contingents que la borne du port (VF-87, ressources bornées) : la liste des contingents devient une
 * liste {@code IN}. Refus explicite avant toute requête, jamais une lecture partielle.
 */
public class LectureCedulesTropVaste extends RegleMetierViolee {

    public static final String CODE = "prevision.cedules.lecture-trop-vaste";

    public LectureCedulesTropVaste() {
        super(CODE);
    }
}
