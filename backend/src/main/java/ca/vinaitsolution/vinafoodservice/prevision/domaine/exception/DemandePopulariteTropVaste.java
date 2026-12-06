package ca.vinaitsolution.vinafoodservice.prevision.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;

/**
 * Estimation de popularité qui dépasserait ses bornes (VF-17) : plus de 500 repas demandés ou plus de 1 000 mets observés. Refus
 * explicite, jamais une estimation sur une partie des données.
 */
public class DemandePopulariteTropVaste extends RegleMetierViolee {

    public static final String CODE = "prevision.popularite.trop-vaste";

    public DemandePopulariteTropVaste() {
        super(CODE);
    }
}
