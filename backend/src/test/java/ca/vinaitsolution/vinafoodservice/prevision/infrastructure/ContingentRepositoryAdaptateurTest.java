package ca.vinaitsolution.vinafoodservice.prevision.infrastructure;

import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.CeduleRepository;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.ContingentRepository;
import ca.vinaitsolution.vinafoodservice.prevision.doublure.ContingentRepositoryContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

class ContingentRepositoryAdaptateurTest extends IntegrationPostgres implements ContingentRepositoryContrat {

    @Autowired
    private ContingentRepository contingents;

    @Autowired
    private CeduleRepository cedules;

    @Override
    public ContingentRepository contingents() {
        return contingents;
    }

    @Override
    public CeduleRepository cedules() {
        return cedules;
    }
}
