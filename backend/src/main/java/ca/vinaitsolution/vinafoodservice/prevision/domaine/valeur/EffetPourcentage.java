package ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

/** Effet d'un facteur sur la fréquentation, en pourcentage entier de −100 à +200 (VF-16, CA-3). */
public record EffetPourcentage(Integer valeur) {

    static final int MINIMUM = -100;
    static final int MAXIMUM = 200;
    static final String INVALIDE = "prevision.facteur.effet-invalide";

    public EffetPourcentage {
        if (valeur == null || valeur < MINIMUM || valeur > MAXIMUM) {
            throw ValidationEchouee.surLeChamp("effetPourcentage", INVALIDE);
        }
    }
}
