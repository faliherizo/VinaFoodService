package ca.vinaitsolution.vinafoodservice.menu.doublure;

import ca.vinaitsolution.vinafoodservice.menu.domaine.port.CycleMenusRepository;

class CycleMenusRepositoryMemoireTest implements CycleMenusRepositoryContrat {

    private final CycleMenusRepositoryMemoire memoire = new CycleMenusRepositoryMemoire();

    @Override
    public CycleMenusRepository cycles() {
        return memoire;
    }
}
