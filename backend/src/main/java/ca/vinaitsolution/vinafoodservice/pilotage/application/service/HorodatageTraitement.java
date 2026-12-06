package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;

import java.util.Objects;

/** Identifiant et instant d'un traitement d'anomalie, injectés. */
public record HorodatageTraitement(GenerateurIdentifiant identifiants, Horloge horloge) {

    public HorodatageTraitement {
        Objects.requireNonNull(identifiants, "identifiants");
        Objects.requireNonNull(horloge, "horloge");
    }
}
