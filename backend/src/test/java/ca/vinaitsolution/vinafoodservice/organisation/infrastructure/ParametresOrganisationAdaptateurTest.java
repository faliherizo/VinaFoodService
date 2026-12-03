package ca.vinaitsolution.vinafoodservice.organisation.infrastructure;

import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.ParametresOrganisationRepository;
import ca.vinaitsolution.vinafoodservice.organisation.doublure.ParametresOrganisationContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

class ParametresOrganisationAdaptateurTest extends IntegrationPostgres implements ParametresOrganisationContrat {

    @Autowired
    private ParametresOrganisationRepository parametres;

    @Override
    public ParametresOrganisationRepository parametres() {
        return parametres;
    }
}
