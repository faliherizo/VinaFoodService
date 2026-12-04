package ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

/** Période d'un facteur, du premier au dernier jour inclus, d'au plus 366 jours (VF-16, CA-3). */
public record PeriodeFacteur(LocalDate du, LocalDate au) {

    static final int DUREE_MAXIMALE = 366;
    static final String INVALIDE = "prevision.facteur.periode-invalide";

    public PeriodeFacteur {
        Objects.requireNonNull(du, "du");
        Objects.requireNonNull(au, "au");
        if (au.isBefore(du) || ChronoUnit.DAYS.between(du, au) >= DUREE_MAXIMALE) {
            throw ValidationEchouee.surLeChamp("au", INVALIDE);
        }
    }

    public boolean couvre(LocalDate jour) {
        return !jour.isBefore(du) && !jour.isAfter(au);
    }
}
