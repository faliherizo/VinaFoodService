package ca.vinaitsolution.vinafoodservice.organisation.doublure;

import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.InstallationRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.UniteRepository;

class InstallationRepositoryMemoireTest implements InstallationRepositoryContrat {

    private final InstallationRepositoryMemoire memoire = new InstallationRepositoryMemoire();

    @Override
    public InstallationRepository installations() {
        return memoire;
    }

    @Override
    public UniteRepository unites() {
        return memoire;
    }
}
