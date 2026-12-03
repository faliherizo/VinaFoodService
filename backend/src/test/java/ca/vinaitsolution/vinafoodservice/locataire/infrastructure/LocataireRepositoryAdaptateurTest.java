package ca.vinaitsolution.vinafoodservice.locataire.infrastructure;

import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.LocataireRepository;
import ca.vinaitsolution.vinafoodservice.locataire.doublure.LocataireRepositoryContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

class LocataireRepositoryAdaptateurTest extends IntegrationPostgres implements LocataireRepositoryContrat {

    @Autowired
    private LocataireRepository locataires;

    @Override
    public LocataireRepository locataires() {
        return locataires;
    }
}
