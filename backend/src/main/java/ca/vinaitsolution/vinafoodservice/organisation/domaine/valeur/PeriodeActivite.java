package ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/** Période d'activité : du premier jour inclus à la date de fermeture exclue (ouverte tant qu'elle n'est pas fermée). */
public record PeriodeActivite(LocalDate activeDu, Optional<LocalDate> activeAu) {

    public PeriodeActivite {
        Objects.requireNonNull(activeDu, "activeDu");
        Objects.requireNonNull(activeAu, "activeAu");
    }

    public static PeriodeActivite ouverteLe(LocalDate debut) {
        return new PeriodeActivite(debut, Optional.empty());
    }

    public boolean estFermee() {
        return activeAu.isPresent();
    }

    public boolean estActiveLe(LocalDate jour) {
        return !jour.isBefore(activeDu) && activeAu.map(jour::isBefore).orElse(true);
    }
}
