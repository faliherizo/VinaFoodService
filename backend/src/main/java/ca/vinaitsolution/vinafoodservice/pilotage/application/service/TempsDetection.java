package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Objects;

/** Temps de la détection : l'horloge injectée et le fuseau qui donne son jour à un instant de saisie. */
public record TempsDetection(Horloge horloge, ZoneId fuseau) {

    public TempsDetection {
        Objects.requireNonNull(horloge, "horloge");
        Objects.requireNonNull(fuseau, "fuseau");
    }

    public FenetreDetection depuis(LocalDate depuis) {
        return new FenetreDetection(depuis, horloge.aujourdhui(), horloge.maintenant(), fuseau);
    }
}
