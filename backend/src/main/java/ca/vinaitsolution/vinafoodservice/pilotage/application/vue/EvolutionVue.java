package ca.vinaitsolution.vinafoodservice.pilotage.application.vue;

import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Periodicite;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeRapport;

import java.util.List;
import java.util.Objects;

/** Évolution d'un rapport dans le temps (EF-16) : totaux des périodes successives, du plus ancien au plus récent. */
public record EvolutionVue(TypeRapport rapport, Periodicite periodicite, List<PointEvolutionVue> points) {

    public EvolutionVue {
        Objects.requireNonNull(rapport, "rapport");
        Objects.requireNonNull(periodicite, "periodicite");
        points = List.copyOf(points);
    }
}
