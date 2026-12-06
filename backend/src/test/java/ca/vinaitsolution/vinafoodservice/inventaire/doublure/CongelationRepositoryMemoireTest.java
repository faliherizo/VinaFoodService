package ca.vinaitsolution.vinafoodservice.inventaire.doublure;

import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.CongelationRepository;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.LotRepository;

class CongelationRepositoryMemoireTest implements CongelationRepositoryContrat {

    private final CongelationRepositoryMemoire memoire = new CongelationRepositoryMemoire();
    private final LotRepositoryMemoire lots = new LotRepositoryMemoire();

    @Override
    public CongelationRepository congelations() {
        return memoire;
    }

    @Override
    public LotRepository lots() {
        return lots;
    }
}
