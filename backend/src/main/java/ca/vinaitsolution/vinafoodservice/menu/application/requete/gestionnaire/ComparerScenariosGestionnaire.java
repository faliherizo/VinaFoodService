package ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.menu.application.port.ScenariosLecture;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.ComparerScenariosRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.service.AccesLectureCycle;
import ca.vinaitsolution.vinafoodservice.menu.application.service.CycleSimulable;
import ca.vinaitsolution.vinafoodservice.menu.application.service.Simulateur;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ComparaisonVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ScenarioVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.ScenarioIntrouvable;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PermissionMenu;

import java.util.List;
import java.util.Optional;

/**
 * Scénarios enregistrés d'un cycle comparés côte à côte (VF-20) : recalculés sur la même période, sinon la comparaison n'aurait pas
 * de sens (400). Vide si le cycle est inconnu, d'un autre tenant ou hors de la portée de lecture.
 */
public class ComparerScenariosGestionnaire {

    public static final String PERIODES_DIFFERENTES = "menu.simulation.periodes-differentes";

    private final AccesLectureCycle acces;
    private final ScenariosLecture scenarios;
    private final Simulateur simulateur;

    public ComparerScenariosGestionnaire(AccesLectureCycle acces, ScenariosLecture scenarios, Simulateur simulateur) {
        this.acces = acces;
        this.scenarios = scenarios;
        this.simulateur = simulateur;
    }

    /** @throws ScenarioIntrouvable si l'un des scénarios est inconnu, d'un autre cycle ou d'un autre tenant */
    public Optional<ComparaisonVue> traiter(ComparerScenariosRequete requete) {
        return CycleSimulable.lire(acces, requete.locataire(), requete.cycle(), List.of(PermissionMenu.LIRE.code())).map(cycle -> {
            List<ScenarioVue> lus = requete.scenarios().stream().map(id -> scenarios.scenario(requete.locataire(), requete.cycle(), id)
                    .orElseThrow(ScenarioIntrouvable::new)).toList();
            if (lus.stream().map(ScenarioVue::periode).distinct().count() > 1) {
                throw ValidationEchouee.surLeChamp("ids", PERIODES_DIFFERENTES);
            }
            return new ComparaisonVue(lus.stream().map(scenario -> simulateur.simuler(requete.locataire(),
                    cycle.demande(scenario.periode(), scenario.variations()), Optional.of(scenario.resume()))).toList());
        });
    }
}
