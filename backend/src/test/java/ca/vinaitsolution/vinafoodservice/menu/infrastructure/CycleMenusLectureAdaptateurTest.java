package ca.vinaitsolution.vinafoodservice.menu.infrastructure;

import ca.vinaitsolution.vinafoodservice.menu.application.port.CycleMenusLecture;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.CycleMenusRepository;
import ca.vinaitsolution.vinafoodservice.menu.doublure.CycleMenusLectureContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

class CycleMenusLectureAdaptateurTest extends IntegrationPostgres implements CycleMenusLectureContrat {

    @Autowired
    private CycleMenusRepository cycles;

    @Autowired
    private CycleMenusLecture lecture;

    @Override
    public CycleMenusRepository cycles() {
        return cycles;
    }

    @Override
    public CycleMenusLecture lecture() {
        return lecture;
    }
}
