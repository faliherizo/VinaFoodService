package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import java.time.LocalDate;
import java.util.Objects;

/** Un repas du cycle à la date où il sera servi : ce qu'une recommandation situe (ADR 0143). */
public record RepasDate(LocalDate date, RepasDuCycle repas) {

    public RepasDate {
        Objects.requireNonNull(date, "date");
        Objects.requireNonNull(repas, "repas");
    }
}
