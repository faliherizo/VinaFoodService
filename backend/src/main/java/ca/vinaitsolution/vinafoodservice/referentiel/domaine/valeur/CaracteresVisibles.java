package ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

/** Nombre de derniers caractères laissés visibles dans l'affichage masqué (0 à 4). */
public record CaracteresVisibles(int valeur) {

    public static final int MAXIMUM = 4;
    static final String INVALIDE = "referentiel.type-identifiant.caracteres-visibles-invalide";

    public CaracteresVisibles {
        if (valeur < 0 || valeur > MAXIMUM) {
            throw ValidationEchouee.surLeChamp("caracteresVisibles", INVALIDE);
        }
    }
}
