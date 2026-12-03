package ca.vinaitsolution.vinafoodservice.identite.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.time.Duration;

/** Délai d'inactivité au-delà duquel la session se ferme (B.8.3, ST-25) : de 5 minutes à 8 heures ; 30 minutes par défaut (H-1). */
public record DelaiInactivite(int minutes) {

    public static final DelaiInactivite DEFAUT = new DelaiInactivite(30);
    static final String INVALIDE = "identite.session.inactivite-invalide";
    private static final int MINIMUM = 5;
    private static final int MAXIMUM = 480;

    public DelaiInactivite {
        if (minutes < MINIMUM || minutes > MAXIMUM) {
            throw ValidationEchouee.surLeChamp("inactiviteMinutes", INVALIDE);
        }
    }

    /** Durée d'une session sans activité : l'échéance d'une session locale (ADR 0039). */
    public Duration duree() {
        return Duration.ofMinutes(minutes);
    }

    /** Saisie absente : refusée sur le même champ. */
    public static DelaiInactivite saisi(Integer minutes) {
        if (minutes == null) {
            throw ValidationEchouee.surLeChamp("inactiviteMinutes", INVALIDE);
        }
        return new DelaiInactivite(minutes);
    }
}
