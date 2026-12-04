package ca.vinaitsolution.vinafoodservice.organisation.doublure;

import ca.vinaitsolution.vinafoodservice.organisation.application.port.PartenaireLecture;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.AffectationRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.InstallationRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.PartenaireRepository;

class PartenaireMemoireTest implements PartenaireRepositoryContrat, PartenaireLectureContrat {

    private final PartenaireMemoire memoire = new PartenaireMemoire();
    private final InstallationRepositoryMemoire installations = new InstallationRepositoryMemoire();

    @Override
    public PartenaireRepository partenaires() {
        return memoire;
    }

    @Override
    public AffectationRepository affectations() {
        return memoire;
    }

    @Override
    public PartenaireLecture lecture() {
        return memoire;
    }

    @Override
    public InstallationRepository installations() {
        return installations;
    }
}
