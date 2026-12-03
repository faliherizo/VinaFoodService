package ca.vinaitsolution.vinafoodservice.organisation.infrastructure;

import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.InstallationRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.UniteRepository;
import ca.vinaitsolution.vinafoodservice.organisation.doublure.InstallationRepositoryContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

class InstallationRepositoryAdaptateurTest extends IntegrationPostgres implements InstallationRepositoryContrat {

    @Autowired
    private InstallationRepository installations;

    @Autowired
    private UniteRepository unites;

    @Override
    public InstallationRepository installations() {
        return installations;
    }

    @Override
    public UniteRepository unites() {
        return unites;
    }
}
