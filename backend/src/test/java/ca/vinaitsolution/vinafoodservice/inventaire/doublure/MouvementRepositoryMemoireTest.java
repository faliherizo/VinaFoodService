package ca.vinaitsolution.vinafoodservice.inventaire.doublure;

import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.MouvementRepository;

class MouvementRepositoryMemoireTest implements MouvementRepositoryContrat {

    private final MouvementRepositoryMemoire memoire = new MouvementRepositoryMemoire();

    @Override
    public MouvementRepository mouvements() {
        return memoire;
    }
}
