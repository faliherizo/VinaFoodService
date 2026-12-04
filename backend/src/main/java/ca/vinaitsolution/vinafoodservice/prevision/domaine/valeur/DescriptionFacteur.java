package ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

/** Description d'un facteur, de 2 à 200 caractères une fois les espaces de bord retirés (VF-16, CA-3). */
public record DescriptionFacteur(String valeur) {

    static final int MINIMUM = 2;
    static final int MAXIMUM = 200;
    static final String INVALIDE = "prevision.facteur.description-invalide";

    public DescriptionFacteur {
        valeur = valeur == null ? "" : valeur.strip();
        if (valeur.length() < MINIMUM || valeur.length() > MAXIMUM) {
            throw ValidationEchouee.surLeChamp("description", INVALIDE);
        }
    }
}
