package ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

/** Capacité d'un site : couverts servis par repas, au plus fort de l'occupation. */
public record Capacite(int valeur) {

    static final int MAXIMUM = 100_000;
    static final String INVALIDE = "organisation.capacite-invalide";

    public Capacite {
        if (valeur < 1 || valeur > MAXIMUM) {
            throw ValidationEchouee.surLeChamp("capacite", INVALIDE);
        }
    }
}
