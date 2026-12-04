package ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

/**
 * Seuil de variation du tenant, en pourcentage entier de {@value #MINIMUM} à {@value #MAXIMUM} : un prix qui varie davantage reste
 * en quarantaine jusqu'à son examen (VF-03).
 */
public record SeuilVariation(int pourcentage) {

    public static final SeuilVariation PAR_DEFAUT = new SeuilVariation(25);
    static final int MINIMUM = 1;
    static final int MAXIMUM = 1000;
    static final String INVALIDE = "tarification.parametres.seuil-invalide";

    public SeuilVariation {
        if (pourcentage < MINIMUM || pourcentage > MAXIMUM) {
            throw ValidationEchouee.surLeChamp("seuilVariation", INVALIDE);
        }
    }
}
