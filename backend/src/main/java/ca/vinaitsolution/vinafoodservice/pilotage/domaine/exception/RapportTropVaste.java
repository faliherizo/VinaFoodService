package ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;

/**
 * Rapport qui dépasse une borne de lecture (faits agrégés, lignes exportées) : refus explicite, jamais un rapport calculé sur une
 * partie des données (normes §5) ; l'utilisateur restreint la période ou le site.
 */
public class RapportTropVaste extends RegleMetierViolee {

    public static final String CODE = "pilotage.rapport.trop-vaste";

    public RapportTropVaste() {
        super(CODE);
    }
}
