package ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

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
    /** Champ de la saisie de l'administration (VF-40). */
    public static final String CHAMP = "dureeHorsLigneHeures";
    public static final String INVALIDE = "synchronisation.parametres.duree-invalide";

    public DureeHorsLigne {
        if (heures < MINIMUM || heures > MAXIMUM) {
            throw new IllegalArgumentException("Durée hors ligne hors bornes : " + heures);
        }
    }

    /**
     * Durée saisie par l'administration du tenant.
     *
     * @throws ValidationEchouee sur {@value #CHAMP} si elle est absente ou hors des bornes
     */
    public static DureeHorsLigne saisie(Integer heures) {
        if (heures == null || heures < MINIMUM || heures > MAXIMUM) {
            throw ValidationEchouee.surLeChamp(CHAMP, INVALIDE);
        }
        return new DureeHorsLigne(heures);
    }

    /** Instant où expirent des données téléchargées à {@code depuis}. */
    public Instant echeance(Instant depuis) {
        return depuis.plus(Duration.ofHours(heures));
    }

    /** Instant avant lequel des données téléchargées sont expirées à {@code maintenant}. */
    public Instant origine(Instant maintenant) {
        return maintenant.minus(Duration.ofHours(heures));
    }
}
