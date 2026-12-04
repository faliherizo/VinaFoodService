package ca.vinaitsolution.vinafoodservice.tarification.infrastructure;

import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.port.ContratRepository;
import ca.vinaitsolution.vinafoodservice.tarification.doublure.ContratRepositoryContrat;
import org.springframework.beans.factory.annotation.Autowired;

/** Contrat du dépôt des contrats contre PostgreSQL : numéro unique par tenant (contrainte), prix convenus en ajout seul. */
class ContratRepositoryAdaptateurTest extends IntegrationPostgres implements ContratRepositoryContrat {

    @Autowired
    private ContratRepository contrats;

    @Override
    public ContratRepository contrats() {
        return contrats;
    }
}
