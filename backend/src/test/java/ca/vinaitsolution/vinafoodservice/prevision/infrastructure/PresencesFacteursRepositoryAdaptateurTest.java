package ca.vinaitsolution.vinafoodservice.prevision.infrastructure;

import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.FacteurRepository;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.ParametresPrevisionRepository;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.PresenceReelleRepository;
import ca.vinaitsolution.vinafoodservice.prevision.doublure.PresencesFacteursRepositoryContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

class PresencesFacteursRepositoryAdaptateurTest extends IntegrationPostgres implements PresencesFacteursRepositoryContrat {

    @Autowired
    private PresenceReelleRepository presences;

    @Autowired
    private FacteurRepository facteurs;

    @Autowired
    private ParametresPrevisionRepository parametres;

    @Override
    public PresenceReelleRepository presences() {
        return presences;
    }

    @Override
    public FacteurRepository facteurs() {
        return facteurs;
    }

    @Override
    public ParametresPrevisionRepository parametres() {
        return parametres;
    }
}
