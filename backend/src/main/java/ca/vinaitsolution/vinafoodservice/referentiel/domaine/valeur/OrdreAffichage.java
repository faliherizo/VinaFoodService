package ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

/** Rang d'affichage d'une valeur dans les listes (croissant). */
public record OrdreAffichage(int valeur) {

    static final int MAXIMUM = 9_999;
    static final String INVALIDE = "referentiel.valeur.ordre-invalide";

    public OrdreAffichage {
        if (valeur < 0 || valeur > MAXIMUM) {
            throw ValidationEchouee.surLeChamp("ordre", INVALIDE);
        }
    }
}
