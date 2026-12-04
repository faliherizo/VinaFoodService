package ca.vinaitsolution.vinafoodservice.organisation.infrastructure;

import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.InstallationRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.LieuStockageRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.RegionRepository;
import ca.vinaitsolution.vinafoodservice.organisation.doublure.InstallationRepositoryContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

class InstallationRepositoryAdaptateurTest extends IntegrationPostgres implements InstallationRepositoryContrat {

    @Autowired
    private InstallationRepository installations;

    @Autowired
    private LieuStockageRepository lieux;

    @Autowired
    private RegionRepository regions;

    @Override
    public InstallationRepository installations() {
        return installations;
    }

    @Override
    public LieuStockageRepository lieux() {
        return lieux;
    }

    @Override
    public RegionRepository regions() {
        return regions;
    }
}
