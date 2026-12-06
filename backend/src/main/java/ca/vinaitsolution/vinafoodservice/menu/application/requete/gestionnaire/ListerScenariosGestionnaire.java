package ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.menu.application.port.ScenariosLecture;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.ListerScenariosRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.service.AccesLectureCycle;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ScenarioResumeVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PermissionMenu;

import java.util.Optional;

/** Scénarios enregistrés d'un cycle, paginés (VF-20) ; vide si le cycle est inconnu, d'un autre tenant ou hors portée. */
public class ListerScenariosGestionnaire {

    private final AccesLectureCycle acces;
    private final ScenariosLecture scenarios;

    public ListerScenariosGestionnaire(AccesLectureCycle acces, ScenariosLecture scenarios) {
        this.acces = acces;
        this.scenarios = scenarios;
    }

    public Optional<Page<ScenarioResumeVue>> traiter(ListerScenariosRequete requete) {
        if (!acces.estVisible(requete.locataire(), requete.cycle(), PermissionMenu.LIRE.code())) {
            return Optional.empty();
        }
        return Optional.of(scenarios.scenarios(requete.locataire(), requete.cycle(), requete.pagination()));
    }
}
