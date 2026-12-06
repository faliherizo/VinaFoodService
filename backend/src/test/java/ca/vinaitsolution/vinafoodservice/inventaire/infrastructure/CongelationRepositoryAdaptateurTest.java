package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure;

import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.CongelationRepository;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.LotRepository;
import ca.vinaitsolution.vinafoodservice.inventaire.doublure.CongelationRepositoryContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

class CongelationRepositoryAdaptateurTest extends IntegrationPostgres implements CongelationRepositoryContrat {

    @Autowired
    private CongelationRepository congelations;
    @Autowired
    private LotRepository lots;

    @Override
    public CongelationRepository congelations() {
        return congelations;
    }

    @Override
    public LotRepository lots() {
        return lots;
    }
}
