package ca.vinaitsolution.vinafoodservice.organisation.doublure;

import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.InstallationRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.LieuStockageRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.RegionRepository;

class InstallationRepositoryMemoireTest implements InstallationRepositoryContrat {

    private final InstallationRepositoryMemoire memoire = new InstallationRepositoryMemoire();

    @Override
    public InstallationRepository installations() {
        return memoire;
    }

    @Override
    public LieuStockageRepository lieux() {
        return memoire;
    }

    @Override
    public RegionRepository regions() {
        return memoire;
    }
}
