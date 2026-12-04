package ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

/** Nombre de jours d'historique observés par la correction des écarts : 7 à 90 (VF-16, CA-10). */
public record FenetreHistorique(Integer valeur) {

    static final int MINIMUM = 7;
    static final int MAXIMUM = 90;
    static final String INVALIDE = "prevision.parametres.fenetre-invalide";

    public FenetreHistorique {
        if (valeur == null || valeur < MINIMUM || valeur > MAXIMUM) {
            throw ValidationEchouee.surLeChamp("fenetreJours", INVALIDE);
        }
    }
}
