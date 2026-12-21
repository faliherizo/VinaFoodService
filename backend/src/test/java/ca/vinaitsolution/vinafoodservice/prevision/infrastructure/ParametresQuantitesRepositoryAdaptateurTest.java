package ca.vinaitsolution.vinafoodservice.prevision.infrastructure;

import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.ParametresQuantitesRepository;
import ca.vinaitsolution.vinafoodservice.prevision.doublure.ParametresQuantitesRepositoryContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

/** Contrat des paramètres des quantités recommandées (VF-18) contre PostgreSQL. */
class ParametresQuantitesRepositoryAdaptateurTest extends IntegrationPostgres implements ParametresQuantitesRepositoryContrat {

    @Autowired
    private ParametresQuantitesRepository parametres;

    @Override
    public ParametresQuantitesRepository parametres() {
        return parametres;
    }
}
