package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.OptionalInt;

/**
 * Période examinée par une recommandation (ADR 0143) : du premier jour, {@value #MINIMUM} à {@value #MAXIMUM} jours ; on ne propose
 * rien au-delà, la borne fait partie des facteurs publiés.
 */
public record Horizon(LocalDate du, int jours) {

    public static final int MINIMUM = 1;
    public static final int MAXIMUM = 28;
    public static final int PAR_DEFAUT = 14;
    public static final String INVALIDE = "menu.recommandation.horizon-invalide";

    public Horizon {
        Objects.requireNonNull(du, "du");
        if (jours < MINIMUM || jours > MAXIMUM) {
            throw ValidationEchouee.surLeChamp("horizonJours", INVALIDE);
        }
    }

    public LocalDate au() {
        return du.plusDays(jours - 1L);
    }

    /** Repas composés servis dans l'horizon, par date puis par repas ; aucun avant le premier jour du cycle. */
    public List<RepasDate> repas(MenusCycle menus, LocalDate debut) {
        List<RepasDate> servis = new ArrayList<>();
        du.datesUntil(au().plusDays(1)).forEach(date -> {
            OptionalInt jour = menus.duree().jourDuCycle(debut, date);
            if (jour.isPresent()) {
                menus.repas().keySet().stream().filter(repas -> repas.jour() == jour.getAsInt())
                        .forEach(repas -> servis.add(new RepasDate(date, repas)));
            }
        });
        return List.copyOf(servis);
    }

    /** Jours d'événement (journées d'exception du cycle) dans l'horizon. */
    public long evenements(MenusCycle menus, LocalDate debut) {
        return du.datesUntil(au().plusDays(1)).map(date -> menus.duree().jourDuCycle(debut, date))
                .filter(jour -> jour.isPresent() && menus.estException(jour.getAsInt())).count();
    }
}
