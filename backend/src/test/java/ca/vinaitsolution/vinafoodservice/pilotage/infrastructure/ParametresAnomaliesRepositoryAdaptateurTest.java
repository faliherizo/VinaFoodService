package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.doublure.ParametresAnomaliesRepositoryContrat;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.ParametresAnomaliesRepository;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.UUID;

class ParametresAnomaliesRepositoryAdaptateurTest extends IntegrationPostgres implements ParametresAnomaliesRepositoryContrat {

    @Autowired
    private ParametresAnomaliesRepository parametres;
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());

    @Override
    public ParametresAnomaliesRepository parametres() {
        return parametres;
    }

    @Override
    public LocataireId locataire() {
        return locataire;
    }
}
