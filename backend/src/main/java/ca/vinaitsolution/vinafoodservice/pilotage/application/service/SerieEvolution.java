package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Periodicite;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeRapport;

import java.util.Objects;

/** Série validée d'une évolution (EF-16) : type de rapport, périodicité, nombre de périodes (2 à 12). */
public record SerieEvolution(TypeRapport rapport, Periodicite periodicite, int nombre) {

    public SerieEvolution {
        Objects.requireNonNull(rapport, "rapport");
        Objects.requireNonNull(periodicite, "periodicite");
    }
}
