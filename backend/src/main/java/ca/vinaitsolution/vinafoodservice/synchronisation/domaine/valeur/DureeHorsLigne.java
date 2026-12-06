package ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur;

import java.time.Duration;
import java.time.Instant;

/**
 * Durée de vie des données d'un site sur la tablette, paramètre du tenant (ADR 0102) : au-delà, les données sont expirées et une
 * saisie plus ancienne est refusée. Une heure à trente jours ; {@link #PAR_DEFAUT 72 heures} tant que le tenant n'a rien réglé.
 */
public record DureeHorsLigne(int heures) {

    public static final int MINIMUM = 1;
    public static final int MAXIMUM = 720;
    public static final DureeHorsLigne PAR_DEFAUT = new DureeHorsLigne(72);

    public DureeHorsLigne {
        if (heures < MINIMUM || heures > MAXIMUM) {
            throw new IllegalArgumentException("Durée hors ligne hors bornes : " + heures);
        }
    }

    /** Instant où expirent des données téléchargées à {@code depuis}. */
    public Instant echeance(Instant depuis) {
        return depuis.plus(Duration.ofHours(heures));
    }
}
