package ca.vinaitsolution.vinafoodservice.pilotage.application.vue;

import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.LigneRapport;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Periode;

import java.util.Objects;

/** Total d'une période de l'évolution (EF-16) : montant, portions, coût par portion, montant minimal. */
public record PointEvolutionVue(Periode periode, LigneRapport.Valeurs valeurs) {

    public PointEvolutionVue {
        Objects.requireNonNull(periode, "periode");
        Objects.requireNonNull(valeurs, "valeurs");
    }
}
