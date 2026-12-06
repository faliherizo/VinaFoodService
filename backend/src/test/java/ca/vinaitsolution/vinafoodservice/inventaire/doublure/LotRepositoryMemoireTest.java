package ca.vinaitsolution.vinafoodservice.inventaire.doublure;

import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.LotRepository;

class LotRepositoryMemoireTest implements LotRepositoryContrat {

    private final LotRepositoryMemoire memoire = new LotRepositoryMemoire();

    @Override
    public LotRepository lots() {
        return memoire;
    }
}
