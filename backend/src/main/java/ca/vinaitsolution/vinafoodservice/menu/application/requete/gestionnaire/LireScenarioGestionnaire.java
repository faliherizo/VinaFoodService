package ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.menu.application.port.ScenariosLecture;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.LireScenarioRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.service.AccesLectureCycle;
import ca.vinaitsolution.vinafoodservice.menu.application.service.CycleSimulable;
import ca.vinaitsolution.vinafoodservice.menu.application.service.Simulateur;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ScenarioVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.SimulationVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.ScenarioIntrouvable;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PermissionMenu;

import java.util.List;
import java.util.Optional;

/**
 * Un scénario enregistré, recalculé sur les données du moment (VF-20, ADR 0151) : la simulation dit quand elle a été calculée.
 * Vide si le cycle est inconnu, d'un autre tenant ou hors de la portée de lecture.
 */
public class LireScenarioGestionnaire {

    private final AccesLectureCycle acces;
    private final ScenariosLecture scenarios;
    private final Simulateur simulateur;

    public LireScenarioGestionnaire(AccesLectureCycle acces, ScenariosLecture scenarios, Simulateur simulateur) {
        this.acces = acces;
        this.scenarios = scenarios;
        this.simulateur = simulateur;
    }

    /** @throws ScenarioIntrouvable si le scénario est inconnu, d'un autre cycle ou d'un autre tenant */
    public Optional<SimulationVue> traiter(LireScenarioRequete requete) {
        return CycleSimulable.lire(acces, requete.locataire(), requete.cycle(), List.of(PermissionMenu.LIRE.code())).map(cycle -> {
            ScenarioVue scenario = scenarios.scenario(requete.locataire(), requete.cycle(), requete.scenario())
                    .orElseThrow(ScenarioIntrouvable::new);
            return simulateur.simuler(requete.locataire(), cycle.demande(scenario.periode(), scenario.variations()),
                    Optional.of(scenario.resume()));
        });
    }
}
