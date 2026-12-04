package ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

/** Observations requises avant de corriger les écarts : 1 à 60 (VF-16, CA-10). */
public record MinimumObservations(Integer valeur) {

    static final int MINIMUM = 1;
    static final int MAXIMUM = 60;
    static final String INVALIDE = "prevision.parametres.minimum-invalide";

    public MinimumObservations {
        if (valeur == null || valeur < MINIMUM || valeur > MAXIMUM) {
            throw ValidationEchouee.surLeChamp("minimumObservations", INVALIDE);
        }
    }
}
