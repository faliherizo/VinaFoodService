package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure;

import ca.vinaitsolution.vinafoodservice.approvisionnement.doublure.NumerosCommandeRepositoryContrat;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.NumerosCommandeRepository;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

/** Contrat du compteur des numéros contre PostgreSQL réel : insertion ou incrément atomique (VF-09). */
class NumerosCommandeRepositoryAdaptateurTest extends IntegrationPostgres implements NumerosCommandeRepositoryContrat {

    @Autowired
    private NumerosCommandeRepository numeros;

    @Override
    public NumerosCommandeRepository numeros() {
        return numeros;
    }
}
