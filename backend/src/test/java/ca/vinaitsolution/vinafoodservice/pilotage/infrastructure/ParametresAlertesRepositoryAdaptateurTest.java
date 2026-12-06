package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.doublure.ParametresAlertesRepositoryContrat;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.ParametresAlertesRepository;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.UUID;

class ParametresAlertesRepositoryAdaptateurTest extends IntegrationPostgres implements ParametresAlertesRepositoryContrat {

    @Autowired
    private ParametresAlertesRepository parametres;
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());

    @Override
    public ParametresAlertesRepository parametres() {
        return parametres;
    }

    @Override
    public LocataireId locataire() {
        return locataire;
    }
}
