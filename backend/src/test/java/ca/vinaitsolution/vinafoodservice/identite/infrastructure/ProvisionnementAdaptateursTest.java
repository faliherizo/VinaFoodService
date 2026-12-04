package ca.vinaitsolution.vinafoodservice.identite.infrastructure;

import ca.vinaitsolution.vinafoodservice.identite.domaine.port.AttributionFederationRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.CompteProvisionneRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.GroupeProvisionneRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.JetonScimRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.ProtectionAdministrationRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.RoleRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.UtilisateurRepository;
import ca.vinaitsolution.vinafoodservice.identite.doublure.ProvisionnementRepositoriesContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

/** Contrat du provisionnement SCIM contre les adaptateurs Spring Data JPA et PostgreSQL réel, RLS forcée (ADR 0111). */
class ProvisionnementAdaptateursTest extends IntegrationPostgres implements ProvisionnementRepositoriesContrat {

    @Autowired
    private JetonScimRepository jetons;

    @Autowired
    private CompteProvisionneRepository comptes;

    @Autowired
    private GroupeProvisionneRepository groupes;

    @Autowired
    private AttributionFederationRepository federation;

    @Autowired
    private ProtectionAdministrationRepository protections;

    @Autowired
    private UtilisateurRepository utilisateurs;

    @Autowired
    private RoleRepository roles;

    @Override
    public JetonScimRepository jetons() {
        return jetons;
    }

    @Override
    public CompteProvisionneRepository comptes() {
        return comptes;
    }

    @Override
    public GroupeProvisionneRepository groupes() {
        return groupes;
    }

    @Override
    public AttributionFederationRepository federation() {
        return federation;
    }

    @Override
    public ProtectionAdministrationRepository protections() {
        return protections;
    }

    @Override
    public UtilisateurRepository utilisateurs() {
        return utilisateurs;
    }

    @Override
    public RoleRepository roles() {
        return roles;
    }
}
