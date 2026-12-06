package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;

/** Jours de menus que couvre un calcul de besoins ou une commande : de 1 à {@value #JOURS_MAXIMUM} jours, bornes incluses. */
public record PeriodeBesoins(LocalDate du, LocalDate au) {

    public static final int JOURS_MAXIMUM = 31;
    public static final String INVALIDE = "approvisionnement.besoins.periode-invalide";

    public PeriodeBesoins {
        if (du == null) {
            throw ValidationEchouee.surLeChamp("du", INVALIDE);
        }
        if (au == null || au.isBefore(du) || ChronoUnit.DAYS.between(du, au) >= JOURS_MAXIMUM) {
            throw ValidationEchouee.surLeChamp("au", INVALIDE);
        }
    }

    public List<LocalDate> jours() {
        return du.datesUntil(au.plusDays(1)).toList();
    }

    public boolean contient(LocalDate jour) {
        Objects.requireNonNull(jour, "jour");
        return !jour.isBefore(du) && !jour.isAfter(au);
    }
}
