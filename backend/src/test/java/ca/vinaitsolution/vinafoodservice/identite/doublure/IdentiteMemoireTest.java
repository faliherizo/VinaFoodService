package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.identite.domaine.port.AttributionRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.RoleRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.UtilisateurRepository;

class IdentiteMemoireTest implements IdentiteRepositoryContrat {

    private final IdentiteMemoire memoire = new IdentiteMemoire();

    @Override
    public RoleRepository roles() {
        return memoire;
    }

    @Override
    public UtilisateurRepository utilisateurs() {
        return memoire;
    }

    @Override
    public AttributionRepository attributions() {
        return memoire;
    }
}
