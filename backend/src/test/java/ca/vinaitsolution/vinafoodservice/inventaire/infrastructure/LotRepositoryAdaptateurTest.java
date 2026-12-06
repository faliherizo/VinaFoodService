package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure;

import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.LotRepository;
import ca.vinaitsolution.vinafoodservice.inventaire.doublure.LotRepositoryContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

class LotRepositoryAdaptateurTest extends IntegrationPostgres implements LotRepositoryContrat {

    @Autowired
    private LotRepository lots;

    @Override
    public LotRepository lots() {
        return lots;
    }
}
