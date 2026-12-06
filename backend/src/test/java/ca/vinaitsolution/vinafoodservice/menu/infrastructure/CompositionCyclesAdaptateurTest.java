package ca.vinaitsolution.vinafoodservice.menu.infrastructure;

import ca.vinaitsolution.vinafoodservice.menu.application.port.HistoriqueMenusLecture;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.CycleMenusRepository;
import ca.vinaitsolution.vinafoodservice.menu.doublure.CompositionCyclesContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

/** Composition des cycles et historique contre PostgreSQL (RLS forcée), même contrat que la doublure. */
class CompositionCyclesAdaptateurTest extends IntegrationPostgres implements CompositionCyclesContrat {

    @Autowired
    private CycleMenusRepository cycles;

    @Autowired
    private HistoriqueMenusLecture historique;

    @Override
    public CycleMenusRepository cycles() {
        return cycles;
    }

    @Override
    public HistoriqueMenusLecture historique() {
        return historique;
    }
}
