package ca.vinaitsolution.vinafoodservice.menu.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.port.ScenariosLecture;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.ScenarioSimulationRepository;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
import ca.vinaitsolution.vinafoodservice.menu.doublure.ScenariosSimulationContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.UUID;

/** Scénarios de simulation contre PostgreSQL (RLS forcée, variations en JSONB), même contrat que la doublure. */
class ScenarioSimulationRepositoryAdaptateurTest extends IntegrationPostgres implements ScenariosSimulationContrat {

    @Autowired
    private ScenarioSimulationRepository scenarios;

    @Autowired
    private ScenariosLecture lecture;

    @Override
    public ScenarioSimulationRepository scenarios() {
        return scenarios;
    }

    @Override
    public ScenariosLecture lecture() {
        return lecture;
    }

    @Override
    public CycleId cycle(LocataireId locataire) {
        UUID id = UUID.randomUUID();
        proprietaire().sql("""
                INSERT INTO menu.cycle_menus (locataire_id, id, site_id, nom, duree_jours, debut, etat)
                VALUES (:t, :id, gen_random_uuid(), 'Cycle d''essai', 7, DATE '2026-12-07', 'BROUILLON')
                """).param("t", locataire.valeur()).param("id", id).update();
        return new CycleId(id);
    }
}
