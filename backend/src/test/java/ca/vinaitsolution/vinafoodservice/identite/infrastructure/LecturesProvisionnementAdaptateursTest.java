package ca.vinaitsolution.vinafoodservice.identite.infrastructure;

import ca.vinaitsolution.vinafoodservice.identite.application.port.FederationLecture;
import ca.vinaitsolution.vinafoodservice.identite.application.port.ProvisionnementLecture;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.CompteProvisionneRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.GroupeProvisionneRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.JetonScimRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.ProtectionAdministrationRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.RoleRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.UtilisateurRepository;
import ca.vinaitsolution.vinafoodservice.identite.doublure.FederationLectureContrat;
import ca.vinaitsolution.vinafoodservice.identite.doublure.ProvisionnementLectureContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

/** Contrats des lectures de la fédération et du provisionnement contre les adaptateurs JdbcClient et PostgreSQL réel (ADR 0111). */
class LecturesProvisionnementAdaptateursTest extends IntegrationPostgres implements FederationLectureContrat, ProvisionnementLectureContrat {

    @Autowired
    private JetonScimRepository jetons;
    @Autowired
    private CompteProvisionneRepository comptes;
    @Autowired
    private GroupeProvisionneRepository groupes;
    @Autowired
    private ProtectionAdministrationRepository protections;
    @Autowired
    private UtilisateurRepository utilisateurs;
    @Autowired
    private RoleRepository roles;
    @Autowired
    private FederationLecture federation;
    @Autowired
    private ProvisionnementLecture provisionnement;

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

    @Override
    public FederationLecture federationLecture() {
        return federation;
    }

    @Override
    public ProvisionnementLecture provisionnementLecture() {
        return provisionnement;
    }
}
