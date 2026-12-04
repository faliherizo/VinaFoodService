package ca.vinaitsolution.vinafoodservice.organisation.infrastructure;

import ca.vinaitsolution.vinafoodservice.organisation.application.port.PartenaireLecture;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.AffectationRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.InstallationRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.PartenaireRepository;
import ca.vinaitsolution.vinafoodservice.organisation.doublure.PartenaireLectureContrat;
import ca.vinaitsolution.vinafoodservice.organisation.doublure.PartenaireRepositoryContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

class PartenaireRepositoryAdaptateurTest extends IntegrationPostgres implements PartenaireRepositoryContrat, PartenaireLectureContrat {

    @Autowired
    private PartenaireRepository partenaires;

    @Autowired
    private AffectationRepository affectations;

    @Autowired
    private InstallationRepository installations;

    @Autowired
    private PartenaireLecture lecture;

    @Override
    public PartenaireLecture lecture() {
        return lecture;
    }

    @Override
    public PartenaireRepository partenaires() {
        return partenaires;
    }

    @Override
    public AffectationRepository affectations() {
        return affectations;
    }

    @Override
    public InstallationRepository installations() {
        return installations;
    }
}
