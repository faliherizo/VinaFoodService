package ca.vinaitsolution.vinafoodservice.menu.doublure;

import ca.vinaitsolution.vinafoodservice.menu.application.port.CycleMenusLecture;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.CycleMenusRepository;

class CycleMenusLectureMemoireTest implements CycleMenusLectureContrat {

    private final CycleMenusRepositoryMemoire memoire = new CycleMenusRepositoryMemoire();
    private final CycleMenusLectureMemoire lecture = new CycleMenusLectureMemoire(memoire);

    @Override
    public CycleMenusRepository cycles() {
        return memoire;
    }

    @Override
    public CycleMenusLecture lecture() {
        return lecture;
    }
}
