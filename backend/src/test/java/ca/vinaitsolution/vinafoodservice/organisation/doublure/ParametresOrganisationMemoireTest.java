package ca.vinaitsolution.vinafoodservice.organisation.doublure;

import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.ParametresOrganisationRepository;

class ParametresOrganisationMemoireTest implements ParametresOrganisationContrat {

    private final ParametresOrganisationMemoire memoire = new ParametresOrganisationMemoire();

    @Override
    public ParametresOrganisationRepository parametres() {
        return memoire;
    }
}
