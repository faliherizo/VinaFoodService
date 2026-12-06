package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure;

import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.MouvementRepository;
import ca.vinaitsolution.vinafoodservice.inventaire.doublure.MouvementRepositoryContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

class MouvementRepositoryAdaptateurTest extends IntegrationPostgres implements MouvementRepositoryContrat {

    @Autowired
    private MouvementRepository mouvements;

    @Override
    public MouvementRepository mouvements() {
        return mouvements;
    }
}
