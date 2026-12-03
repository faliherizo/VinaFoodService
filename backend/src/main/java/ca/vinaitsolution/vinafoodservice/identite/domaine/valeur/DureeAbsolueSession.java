package ca.vinaitsolution.vinafoodservice.identite.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.time.Duration;

/**
 * Durée absolue d'une session (ASVS V3.3.2) réglée par le tenant : au-delà, quelle que soit l'activité, la personne s'authentifie de
 * nouveau. De 1 h à 24 h ; elle ne fait que resserrer celle de la plateforme.
 */
public record DureeAbsolueSession(int minutes) {

    static final String INVALIDE = "identite.session.duree-absolue-invalide";
    private static final int MINIMUM = 60;
    private static final int MAXIMUM = 1440;

    public DureeAbsolueSession {
        if (minutes < MINIMUM || minutes > MAXIMUM) {
            throw ValidationEchouee.surLeChamp("dureeAbsolueMinutes", INVALIDE);
        }
    }

    public Duration duree() {
        return Duration.ofMinutes(minutes);
    }
}
