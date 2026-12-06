package ca.vinaitsolution.vinafoodservice.menu.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.port.ScenariosLecture;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ScenarioResumeVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ScenarioVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.ScenarioSimulation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.ScenarioSimulationRepository;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ScenarioId;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Doublure en mémoire des scénarios de simulation, en ajout seul ; même contrat que l'adaptateur PostgreSQL. */
public final class ScenariosMemoire implements ScenarioSimulationRepository, ScenariosLecture {

    private final List<ScenarioSimulation> scenarios = new ArrayList<>();

    @Override
    public void ajouter(ScenarioSimulation scenario) {
        scenarios.add(scenario);
    }

    @Override
    public Optional<ScenarioSimulation> charger(LocataireId locataire, CycleId cycle, ScenarioId scenario) {
        return du(locataire, cycle).stream().filter(lu -> lu.id().equals(scenario)).findFirst();
    }

    @Override
    public long compter(LocataireId locataire, CycleId cycle) {
        return du(locataire, cycle).size();
    }

    @Override
    public Page<ScenarioResumeVue> scenarios(LocataireId locataire, CycleId cycle, Pagination pagination) {
        List<ScenarioResumeVue> tous = du(locataire, cycle).stream()
                .sorted(Comparator.comparing((ScenarioSimulation lu) -> lu.creation().le()).reversed()
                        .thenComparing(lu -> lu.id().valeur()))
                .map(ScenariosMemoire::resume).toList();
        int debut = Math.min((pagination.page() - 1) * pagination.taille(), tous.size());
        return new Page<>(tous.subList(debut, Math.min(debut + pagination.taille(), tous.size())), pagination.page(),
                pagination.taille(), tous.size());
    }

    @Override
    public Optional<ScenarioVue> scenario(LocataireId locataire, CycleId cycle, ScenarioId scenario) {
        return charger(locataire, cycle, scenario).map(lu -> new ScenarioVue(resume(lu), lu.definition().periode(),
                lu.definition().variations()));
    }

    private List<ScenarioSimulation> du(LocataireId locataire, CycleId cycle) {
        return scenarios.stream().filter(lu -> lu.locataire().equals(locataire) && lu.definition().cycle().equals(cycle)).toList();
    }

    private static ScenarioResumeVue resume(ScenarioSimulation scenario) {
        return new ScenarioResumeVue(scenario.id().valeur(), scenario.definition().nom().valeur(), scenario.definition().periode().du(),
                scenario.definition().periode().jours(), scenario.definition().variations().liste().size(),
                scenario.creation().par().sujet(), scenario.creation().le());
    }
}
