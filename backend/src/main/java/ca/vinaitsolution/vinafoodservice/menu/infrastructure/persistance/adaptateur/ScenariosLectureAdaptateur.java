package ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.menu.application.port.ScenariosLecture;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ScenarioResumeVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ScenarioVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ScenarioId;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.depot.ScenarioSimulationDepot;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.mappeur.SimulationPersistanceMappeur;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/** Scénarios de simulation enregistrés : pagination en base, du plus récent au plus ancien (ADR 0151). */
@Component
public class ScenariosLectureAdaptateur implements ScenariosLecture {

    private final ScenarioSimulationDepot depot;
    private final SimulationPersistanceMappeur mappeur;
    private final PorteeLocataire portee;

    public ScenariosLectureAdaptateur(ScenarioSimulationDepot depot, SimulationPersistanceMappeur mappeur, PorteeLocataire portee) {
        this.depot = depot;
        this.mappeur = mappeur;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ScenarioResumeVue> scenarios(LocataireId locataire, CycleId cycle, Pagination pagination) {
        portee.appliquer(locataire);
        org.springframework.data.domain.Page<ScenarioResumeVue> lue = depot.duCycle(locataire.valeur(), cycle.valeur(),
                PageRequest.of(pagination.page() - 1, pagination.taille())).map(mappeur::resume);
        return new Page<>(lue.getContent(), pagination.page(), pagination.taille(), lue.getTotalElements());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ScenarioVue> scenario(LocataireId locataire, CycleId cycle, ScenarioId scenario) {
        portee.appliquer(locataire);
        return depot.trouver(locataire.valeur(), cycle.valeur(), scenario.valeur()).map(mappeur::vue);
    }
}
