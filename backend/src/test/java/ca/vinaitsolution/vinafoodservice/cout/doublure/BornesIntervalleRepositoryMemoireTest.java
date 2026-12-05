package ca.vinaitsolution.vinafoodservice.cout.doublure;

import ca.vinaitsolution.vinafoodservice.cout.application.port.BornesLecture;
import ca.vinaitsolution.vinafoodservice.cout.domaine.port.BornesIntervalleRepository;

class BornesIntervalleRepositoryMemoireTest implements BornesIntervalleRepositoryContrat {

    private final BornesIntervalleRepositoryMemoire memoire = new BornesIntervalleRepositoryMemoire();

    @Override
    public BornesIntervalleRepository bornes() {
        return memoire;
    }

    @Override
    public BornesLecture lecture() {
        return memoire;
    }
}
