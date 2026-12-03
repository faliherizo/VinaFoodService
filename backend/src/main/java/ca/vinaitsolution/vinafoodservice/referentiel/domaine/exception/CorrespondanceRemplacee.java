package ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;

/** Seule la correspondance en vigueur peut être remplacée ; l'historique ne se réécrit pas. */
public class CorrespondanceRemplacee extends RegleMetierViolee {

    public static final String CODE = "referentiel.correspondance.remplacee";

    public CorrespondanceRemplacee() {
        super(CODE);
    }
}
