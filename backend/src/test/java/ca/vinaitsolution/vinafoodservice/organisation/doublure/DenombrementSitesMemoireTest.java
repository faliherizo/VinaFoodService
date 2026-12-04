package ca.vinaitsolution.vinafoodservice.organisation.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.port.DenombrementSites;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.InstallationRepository;

class DenombrementSitesMemoireTest implements DenombrementSitesContrat {

    private final InstallationRepositoryMemoire installations = new InstallationRepositoryMemoire();
    private final DenombrementSitesMemoire denombrement = new DenombrementSitesMemoire(installations);

    @Override
    public DenombrementSites denombrement() {
        return denombrement;
    }

    @Override
    public InstallationRepository installations() {
        return installations;
    }
}
