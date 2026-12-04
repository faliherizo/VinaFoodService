package ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

/** Nombre de travailleurs d'un contingent : entier de 1 à 100 000. */
public record Effectif(Integer valeur) {

    static final int MINIMUM = 1;
    static final int MAXIMUM = 100_000;
    static final String INVALIDE = "prevision.contingent.effectif-invalide";

    public Effectif {
        if (valeur == null || valeur < MINIMUM || valeur > MAXIMUM) {
            throw ValidationEchouee.surLeChamp("effectif", INVALIDE);
        }
    }
}
