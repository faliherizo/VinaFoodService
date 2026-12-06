package ca.vinaitsolution.vinafoodservice.menu.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ScenarioId;

import java.util.Objects;

/** Un scénario enregistré d'un cycle, recalculé sur les données du moment (VF-20, ADR 0151). */
public record LireScenarioRequete(LocataireId locataire, CycleId cycle, ScenarioId scenario) {

    public LireScenarioRequete {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(cycle, "cycle");
        Objects.requireNonNull(scenario, "scenario");
    }
}
