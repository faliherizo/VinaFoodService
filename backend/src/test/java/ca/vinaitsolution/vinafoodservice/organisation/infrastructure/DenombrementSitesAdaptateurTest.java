package ca.vinaitsolution.vinafoodservice.organisation.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.application.port.DenombrementSites;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.InstallationRepository;
import ca.vinaitsolution.vinafoodservice.organisation.doublure.DenombrementSitesContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

class DenombrementSitesAdaptateurTest extends IntegrationPostgres implements DenombrementSitesContrat {

    @Autowired
    private DenombrementSites denombrement;

    @Autowired
    private InstallationRepository installations;

    @Override
    public DenombrementSites denombrement() {
        return denombrement;
    }

    @Override
    public InstallationRepository installations() {
        return installations;
    }
}
