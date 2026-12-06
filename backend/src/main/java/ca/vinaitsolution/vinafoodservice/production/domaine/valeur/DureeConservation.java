package ca.vinaitsolution.vinafoodservice.production.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

/** Durée de conservation d'un surplus par défaut, en jours entiers de 1 à 30 (paramètre du tenant, référentiels §4). */
public record DureeConservation(Integer jours) {

    static final int MAXIMUM = 30;
    static final String INVALIDE = "production.parametres.duree-invalide";

    public DureeConservation {
        if (jours == null || jours < 1 || jours > MAXIMUM) {
            throw ValidationEchouee.surLeChamp("dureeConservationSurplusJours", INVALIDE);
        }
    }
}
