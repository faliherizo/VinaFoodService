package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.port.AppartenanceOrganisationLecture;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.AppartenanceOrganisationRepository;

class AppartenanceOrganisationMemoireTest implements AppartenanceOrganisationContrat {

    private final AppartenanceOrganisationMemoire memoire = new AppartenanceOrganisationMemoire();

    @Override
    public AppartenanceOrganisationRepository repository() {
        return memoire;
    }

    @Override
    public AppartenanceOrganisationLecture lecture() {
        return memoire;
    }

    @Override
    public Utilisateur compte(LocataireId locataire, String sujet) {
        Utilisateur compte = IdentiteFabrique.utilisateur(locataire, sujet);
        memoire.connaitre(compte);
        return compte;
    }
}
