package ca.vinaitsolution.vinafoodservice.menu.infrastructure;

import ca.vinaitsolution.vinafoodservice.menu.domaine.port.CycleMenusRepository;
import ca.vinaitsolution.vinafoodservice.menu.doublure.CycleMenusRepositoryContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

class CycleMenusRepositoryAdaptateurTest extends IntegrationPostgres implements CycleMenusRepositoryContrat {

    @Autowired
    private CycleMenusRepository cycles;

    @Override
    public CycleMenusRepository cycles() {
        return cycles;
    }
}
