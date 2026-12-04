package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.OptionalInt;

/** Durée d'un cycle de menus, en jours : de 1 à 120 ; après le dernier jour, le cycle recommence au premier. */
public record DureeCycle(Integer jours) {

    static final int MAXIMUM = 120;
    static final String INVALIDE = "menu.cycle.duree-invalide";

    public DureeCycle {
        if (jours == null || jours < 1 || jours > MAXIMUM) {
            throw ValidationEchouee.surLeChamp("dureeJours", INVALIDE);
        }
    }

    /** Jour du cycle (à partir de 1) d'une date, pour un cycle commencé à ce premier jour ; aucun avant le premier jour. */
    public OptionalInt jourDuCycle(LocalDate debut, LocalDate date) {
        long ecoules = ChronoUnit.DAYS.between(debut, date);
        return ecoules < 0 ? OptionalInt.empty() : OptionalInt.of((int) (ecoules % jours) + 1);
    }

    /** Ce jour (à partir de 1) appartient-il au cycle ? */
    public boolean contient(int jour) {
        return jour >= 1 && jour <= jours;
    }
}
