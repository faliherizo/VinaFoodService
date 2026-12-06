package ca.vinaitsolution.vinafoodservice.menu.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.port.ScenariosLecture;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.ScenarioSimulationRepository;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;

import java.util.UUID;

/** La doublure des scénarios respecte le contrat de l'adaptateur PostgreSQL. */
class ScenariosMemoireTest implements ScenariosSimulationContrat {

    private final ScenariosMemoire memoire = new ScenariosMemoire();

    @Override
    public ScenarioSimulationRepository scenarios() {
        return memoire;
    }

    @Override
    public ScenariosLecture lecture() {
        return memoire;
    }

    @Override
    public CycleId cycle(LocataireId locataire) {
        return new CycleId(UUID.randomUUID());
    }
}
