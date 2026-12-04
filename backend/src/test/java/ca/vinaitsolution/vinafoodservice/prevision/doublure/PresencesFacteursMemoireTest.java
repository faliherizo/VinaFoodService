package ca.vinaitsolution.vinafoodservice.prevision.doublure;

import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.FacteurRepository;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.ParametresPrevisionRepository;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.PresenceReelleRepository;

class PresencesFacteursMemoireTest implements PresencesFacteursRepositoryContrat {

    private final PresencesReellesMemoire presences = new PresencesReellesMemoire();
    private final FacteursMemoire facteurs = new FacteursMemoire();
    private final ParametresPrevisionMemoire parametres = new ParametresPrevisionMemoire();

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
