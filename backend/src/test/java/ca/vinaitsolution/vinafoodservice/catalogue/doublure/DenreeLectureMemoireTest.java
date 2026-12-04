package ca.vinaitsolution.vinafoodservice.catalogue.doublure;

import ca.vinaitsolution.vinafoodservice.catalogue.application.port.DenreeLecture;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.port.DenreeRepository;

class DenreeLectureMemoireTest implements DenreeLectureContrat {

    private final DenreeRepositoryMemoire memoire = new DenreeRepositoryMemoire();
    private final DenreeLectureMemoire lecture = new DenreeLectureMemoire(memoire);

    @Override
    public DenreeRepository denrees() {
        return memoire;
    }

    @Override
    public DenreeLecture lecture() {
        return lecture;
    }
}
