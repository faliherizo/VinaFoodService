package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure;

import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.ParametresInventaireRepository;
import ca.vinaitsolution.vinafoodservice.inventaire.doublure.ParametresInventaireRepositoryContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

class ParametresInventaireRepositoryAdaptateurTest extends IntegrationPostgres implements ParametresInventaireRepositoryContrat {

    @Autowired
    private ParametresInventaireRepository parametres;

    @Override
    public ParametresInventaireRepository parametres() {
        return parametres;
    }
}
