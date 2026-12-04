package ca.vinaitsolution.vinafoodservice.identite.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.port.AppartenanceOrganisationLecture;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.AppartenanceOrganisationRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.UtilisateurRepository;
import ca.vinaitsolution.vinafoodservice.identite.doublure.AppartenanceOrganisationContrat;
import ca.vinaitsolution.vinafoodservice.identite.doublure.IdentiteFabrique;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

/** Contrat des appartenances contre PostgreSQL réel (RLS forcée). */
class AppartenanceOrganisationAdaptateurTest extends IntegrationPostgres implements AppartenanceOrganisationContrat {

    @Autowired
    private AppartenanceOrganisationRepository repository;

    @Autowired
    private AppartenanceOrganisationLecture lecture;

    @Autowired
    private UtilisateurRepository utilisateurs;

    @Override
    public AppartenanceOrganisationRepository repository() {
        return repository;
    }

    @Override
    public AppartenanceOrganisationLecture lecture() {
        return lecture;
    }

    @Override
    public Utilisateur compte(LocataireId locataire, String sujet) {
        Utilisateur compte = IdentiteFabrique.utilisateur(locataire, sujet);
        utilisateurs.ajouter(compte);
        return compte;
    }
}
