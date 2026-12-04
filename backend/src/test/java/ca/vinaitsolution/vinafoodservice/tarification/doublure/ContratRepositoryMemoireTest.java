package ca.vinaitsolution.vinafoodservice.tarification.doublure;

import ca.vinaitsolution.vinafoodservice.tarification.domaine.port.ContratRepository;

class ContratRepositoryMemoireTest implements ContratRepositoryContrat {

    private final ContratRepositoryMemoire memoire = new ContratRepositoryMemoire();

    @Override
    public ContratRepository contrats() {
        return memoire;
    }
}
