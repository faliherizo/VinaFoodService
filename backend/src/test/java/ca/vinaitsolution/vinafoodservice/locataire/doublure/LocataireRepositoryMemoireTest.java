package ca.vinaitsolution.vinafoodservice.locataire.doublure;

import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.LocataireRepository;

class LocataireRepositoryMemoireTest implements LocataireRepositoryContrat {

    private final LocataireRepositoryMemoire memoire = new LocataireRepositoryMemoire();

    @Override
    public LocataireRepository locataires() {
        return memoire;
    }
}
