package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.identite.application.port.FederationLecture;
import ca.vinaitsolution.vinafoodservice.identite.application.port.ProvisionnementLecture;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.CompteProvisionneRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.GroupeProvisionneRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.JetonScimRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.ProtectionAdministrationRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.RoleRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.UtilisateurRepository;

/** Contrats des lectures de la fédération et du provisionnement contre leur doublure (ADR 0111). */
class LecturesProvisionnementMemoireTest implements FederationLectureContrat, ProvisionnementLectureContrat {

    private final ProvisionnementMemoire memoire = new ProvisionnementMemoire();
    private final ProtectionAdministrationMemoire protections = new ProtectionAdministrationMemoire();
    private final IdentiteMemoire identite = new IdentiteMemoire();
    private final LecturesProvisionnementMemoire lectures = new LecturesProvisionnementMemoire(memoire, protections, identite);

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

    @Override
    public FederationLecture federationLecture() {
        return lectures;
    }

    @Override
    public ProvisionnementLecture provisionnementLecture() {
        return lectures;
    }
}
