package ca.vinaitsolution.vinafoodservice.menu.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.ScenarioSimulation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ScenarioId;

import java.util.Optional;

/** Scénarios de simulation enregistrés, en ajout seul (ADR 0151). */
public interface ScenarioSimulationRepository {

    void ajouter(ScenarioSimulation scenario);

    /** Le scénario du cycle ; vide s'il est inconnu, d'un autre cycle ou d'un autre tenant. */
    Optional<ScenarioSimulation> charger(LocataireId locataire, CycleId cycle, ScenarioId scenario);

    /** Scénarios enregistrés du cycle : le plafond se vérifie avant l'ajout. */
    long compter(LocataireId locataire, CycleId cycle);
}
