package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure;

import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.PriseInventaireRepository;
import ca.vinaitsolution.vinafoodservice.inventaire.doublure.PriseInventaireRepositoryContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

class PriseInventaireRepositoryAdaptateurTest extends IntegrationPostgres implements PriseInventaireRepositoryContrat {

    @Autowired
    private PriseInventaireRepository prises;

    @Override
    public PriseInventaireRepository prises() {
        return prises;
    }
}
