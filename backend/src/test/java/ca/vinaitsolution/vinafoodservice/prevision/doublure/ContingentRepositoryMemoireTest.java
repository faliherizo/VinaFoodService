package ca.vinaitsolution.vinafoodservice.prevision.doublure;

import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.CeduleRepository;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.ContingentRepository;

class ContingentRepositoryMemoireTest implements ContingentRepositoryContrat {

    private final ContingentRepositoryMemoire memoire = new ContingentRepositoryMemoire();

    @Override
    public ContingentRepository contingents() {
        return memoire;
    }

    @Override
    public CeduleRepository cedules() {
        return memoire;
    }
}
