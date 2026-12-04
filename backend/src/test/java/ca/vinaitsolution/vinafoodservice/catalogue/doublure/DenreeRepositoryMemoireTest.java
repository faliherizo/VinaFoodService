package ca.vinaitsolution.vinafoodservice.catalogue.doublure;

import ca.vinaitsolution.vinafoodservice.catalogue.domaine.port.DenreeRepository;

class DenreeRepositoryMemoireTest implements DenreeRepositoryContrat {

    private final DenreeRepositoryMemoire memoire = new DenreeRepositoryMemoire();

    @Override
    public DenreeRepository denrees() {
        return memoire;
    }
}
