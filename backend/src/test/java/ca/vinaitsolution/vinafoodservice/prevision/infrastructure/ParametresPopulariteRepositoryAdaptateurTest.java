package ca.vinaitsolution.vinafoodservice.prevision.infrastructure;

import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.ParametresPopulariteRepository;
import ca.vinaitsolution.vinafoodservice.prevision.doublure.ParametresPopulariteRepositoryContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

/** Contrat des paramètres de la popularité (VF-17) contre PostgreSQL. */
class ParametresPopulariteRepositoryAdaptateurTest extends IntegrationPostgres implements ParametresPopulariteRepositoryContrat {

    @Autowired
    private ParametresPopulariteRepository parametres;

    @Override
    public ParametresPopulariteRepository parametres() {
        return parametres;
    }
}
