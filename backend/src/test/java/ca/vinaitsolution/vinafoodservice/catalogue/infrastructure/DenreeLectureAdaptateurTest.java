package ca.vinaitsolution.vinafoodservice.catalogue.infrastructure;

import ca.vinaitsolution.vinafoodservice.catalogue.application.port.DenreeLecture;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.port.DenreeRepository;
import ca.vinaitsolution.vinafoodservice.catalogue.doublure.DenreeLectureContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

class DenreeLectureAdaptateurTest extends IntegrationPostgres implements DenreeLectureContrat {

    @Autowired
    private DenreeRepository denrees;

    @Autowired
    private DenreeLecture lecture;

    @Override
    public DenreeRepository denrees() {
        return denrees;
    }

    @Override
    public DenreeLecture lecture() {
        return lecture;
    }
}
