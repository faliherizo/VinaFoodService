package ca.vinaitsolution.vinafoodservice.recette.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

/** Nombre de portions de base d'une recette (EF-04) : entier de 1 à {@value #MAXIMUM}. */
public record Portions(int valeur) {

    public static final int MAXIMUM = 10_000;
    static final String INVALIDES = "recette.portions.invalides";

    public Portions {
        if (valeur < 1 || valeur > MAXIMUM) {
            throw ValidationEchouee.surLeChamp("portionsBase", INVALIDES);
        }
    }

    /** @throws ValidationEchouee sur {@code portionsBase} si la saisie est absente ou hors bornes */
    public static Portions lire(Integer saisie) {
        if (saisie == null) {
            throw ValidationEchouee.surLeChamp("portionsBase", INVALIDES);
        }
        return new Portions(saisie);
    }
}
