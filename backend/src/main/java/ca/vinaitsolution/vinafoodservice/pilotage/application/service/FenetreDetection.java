package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Objects;

/**
 * Jours examinés par la détection (EF-63) : du jour {@code depuis} à aujourd'hui inclus, l'instant présent et le fuseau qui convertit
 * un instant de saisie en jour.
 */
public record FenetreDetection(LocalDate depuis, LocalDate aujourdhui, Instant maintenant, ZoneId fuseau) {

    public FenetreDetection {
        Objects.requireNonNull(depuis, "depuis");
        Objects.requireNonNull(aujourdhui, "aujourdhui");
        Objects.requireNonNull(maintenant, "maintenant");
        Objects.requireNonNull(fuseau, "fuseau");
    }

    public Instant debutDu(LocalDate jour) {
        return jour.atStartOfDay(fuseau).toInstant();
    }

    public LocalDate jourDe(Instant instant) {
        return LocalDate.ofInstant(instant, fuseau);
    }

    /** Le jour est-il examiné (depuis ⩽ jour ⩽ aujourd'hui) ? */
    public boolean examine(LocalDate jour) {
        return !jour.isBefore(depuis) && !jour.isAfter(aujourdhui);
    }
}
