package ca.vinaitsolution.vinafoodservice.traiteur.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PublicateurEvenements;

import java.util.Objects;

/** Horloge, identifiants et publication des événements, injectés dans les écritures du service de traiteur. */
public record EnvironnementTraiteur(Horloge horloge, GenerateurIdentifiant generateur, PublicateurEvenements publicateur) {

    public EnvironnementTraiteur {
        Objects.requireNonNull(horloge, "horloge");
        Objects.requireNonNull(generateur, "generateur");
        Objects.requireNonNull(publicateur, "publicateur");
    }
}
