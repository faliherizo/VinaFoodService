package ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Site hors de la portée de lecture des rapports et des coûts, inconnu ou d'un autre tenant : 404, sans distinction (ADR 0101). */
public class SitePilotageIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "pilotage.site.introuvable";

    public SitePilotageIntrouvable() {
        super(CODE);
    }
}
