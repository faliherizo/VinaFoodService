package ca.vinaitsolution.vinafoodservice.inventaire.doublure;

import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.ParametresInventaireRepository;

class ParametresInventaireRepositoryMemoireTest implements ParametresInventaireRepositoryContrat {

    private final ParametresInventaireRepositoryMemoire memoire = new ParametresInventaireRepositoryMemoire();

    @Override
    public ParametresInventaireRepository parametres() {
        return memoire;
    }
}
