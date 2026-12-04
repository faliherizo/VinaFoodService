package ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * Horaire de travail d'un contingent, en jours (ex. 14-7) : tant de jours présents, puis tant de jours absents, en boucle.
 * Aucun jour absent : présence continue (cafétéria, résidence permanente).
 */
public record Rotation(Integer joursPresents, Integer joursAbsents) {

    static final int PRESENTS_MAXIMUM = 60;
    static final int ABSENTS_MAXIMUM = 60;
    static final String PRESENTS_INVALIDES = "prevision.cedule.jours-presents-invalides";
    static final String ABSENTS_INVALIDES = "prevision.cedule.jours-absents-invalides";

    public Rotation {
        List<ErreurChamp> erreurs = new ArrayList<>();
        if (joursPresents == null || joursPresents < 1 || joursPresents > PRESENTS_MAXIMUM) {
            erreurs.add(new ErreurChamp("joursPresents", PRESENTS_INVALIDES));
        }
        if (joursAbsents == null || joursAbsents < 0 || joursAbsents > ABSENTS_MAXIMUM) {
            erreurs.add(new ErreurChamp("joursAbsents", ABSENTS_INVALIDES));
        }
        if (!erreurs.isEmpty()) {
            throw new ValidationEchouee(erreurs);
        }
    }

    /** Longueur d'un tour complet : jours présents et absents. */
    public int duree() {
        return joursPresents + joursAbsents;
    }

    /** Présent ce jour, pour une rotation commencée à cette première arrivée ; jamais avant la première arrivée. */
    public boolean estPresent(LocalDate premiereArrivee, LocalDate jour) {
        long ecoules = ChronoUnit.DAYS.between(premiereArrivee, jour);
        return ecoules >= 0 && Math.floorMod(ecoules, duree()) < joursPresents;
    }
}
