package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.identite.domaine.port.AttributionFederationRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.CompteProvisionneRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.GroupeProvisionneRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.JetonScimRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.ProtectionAdministrationRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.RoleRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.UtilisateurRepository;

class ProvisionnementMemoireTest implements ProvisionnementRepositoriesContrat {

    private final ProvisionnementMemoire memoire = new ProvisionnementMemoire();
    private final ProtectionAdministrationMemoire protections = new ProtectionAdministrationMemoire();
    private final IdentiteMemoire identite = new IdentiteMemoire();

    @Override
    public JetonScimRepository jetons() {
        return memoire;
    }

    @Override
    public CompteProvisionneRepository comptes() {
        return memoire;
    }

    @Override
    public GroupeProvisionneRepository groupes() {
        return memoire;
    }

    @Override
    public AttributionFederationRepository federation() {
        return memoire;
    }

    @Override
    public ProtectionAdministrationRepository protections() {
        return protections;
    }

    @Override
    public UtilisateurRepository utilisateurs() {
        return identite;
    }

    @Override
    public RoleRepository roles() {
        return identite;
    }
}
