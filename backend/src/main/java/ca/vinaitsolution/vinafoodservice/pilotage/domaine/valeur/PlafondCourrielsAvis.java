package ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

/**
 * Plafond de courriels d'avis par personne et par période de 24 heures, fixé par le tenant (VF-59, ADR 0186) : de {@value #MINIMUM}
 * à {@value #MAXIMUM}, {@value #DEFAUT} sans réglage. Au-delà, les avis restent dans l'application.
 */
public record PlafondCourrielsAvis(int parJour) {

    public static final int MINIMUM = 1;
    public static final int MAXIMUM = 24;
    public static final int DEFAUT = 4;
    public static final String CHAMP = "plafondQuotidien";
    public static final String HORS_BORNES = "pilotage.avis.courriel.plafond-hors-bornes";

    /** @throws ValidationEchouee hors des bornes */
    public PlafondCourrielsAvis {
        if (parJour < MINIMUM || parJour > MAXIMUM) {
            throw ValidationEchouee.surLeChamp(CHAMP, HORS_BORNES);
        }
    }

    public static PlafondCourrielsAvis parDefaut() {
        return new PlafondCourrielsAvis(DEFAUT);
    }
}
