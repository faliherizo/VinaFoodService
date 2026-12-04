package ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

/** Nombre de personnes servies à un repas : entier de 0 à 100 000 (VF-16, CA-1). */
public record NombrePresences(Integer valeur) {

    static final int MINIMUM = 0;
    static final int MAXIMUM = 100_000;
    static final String INVALIDE = "prevision.presence.nombre-invalide";

    public NombrePresences {
        if (valeur == null || valeur < MINIMUM || valeur > MAXIMUM) {
            throw ValidationEchouee.surLeChamp("nombre", INVALIDE);
        }
    }
}
