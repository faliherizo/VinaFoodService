package ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.ScenarioSimulation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.ScenarioSimulationRepository;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ScenarioId;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.depot.ScenarioSimulationDepot;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.mappeur.SimulationPersistanceMappeur;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/** Scénarios de simulation, en ajout seul (ADR 0151), RLS forcée. */
@Repository
public class ScenarioSimulationRepositoryAdaptateur implements ScenarioSimulationRepository {

    private final EntityManager entites;
    private final ScenarioSimulationDepot depot;
    private final SimulationPersistanceMappeur mappeur;
    private final PorteeLocataire portee;

    public ScenarioSimulationRepositoryAdaptateur(EntityManager entites, ScenarioSimulationDepot depot, SimulationPersistanceMappeur mappeur,
                                                  PorteeLocataire portee) {
        this.entites = entites;
        this.depot = depot;
        this.mappeur = mappeur;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(ScenarioSimulation scenario) {
        portee.appliquer(scenario.locataire());
        entites.persist(mappeur.enregistrement(scenario));
        entites.flush();
    }

    @Override
    @Transactional
    public Optional<ScenarioSimulation> charger(LocataireId locataire, CycleId cycle, ScenarioId scenario) {
        portee.appliquer(locataire);
        return depot.trouver(locataire.valeur(), cycle.valeur(), scenario.valeur()).map(mappeur::domaine);
    }

    @Override
    @Transactional
    public long compter(LocataireId locataire, CycleId cycle) {
        portee.appliquer(locataire);
        return depot.compter(locataire.valeur(), cycle.valeur());
    }
}
