package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.identite.application.port.AppartenanceOrganisationLecture;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.AppartenanceOrganisation;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.AppartenanceOrganisationRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.OrganisationPartenaireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot.AppartenanceOrganisationDepot;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.AppartenanceOrganisationJpa;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/** Appartenance des utilisateurs aux organisations partenaires, dans la portée RLS du tenant. */
@Repository
public class AppartenanceOrganisationRepositoryAdaptateur implements AppartenanceOrganisationRepository, AppartenanceOrganisationLecture {

    private final AppartenanceOrganisationDepot depot;
    private final PorteeLocataire portee;

    public AppartenanceOrganisationRepositoryAdaptateur(AppartenanceOrganisationDepot depot, PorteeLocataire portee) {
        this.depot = depot;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void enregistrer(AppartenanceOrganisation appartenance) {
        portee.appliquer(appartenance.locataire());
        depot.enregistrer(appartenance.locataire().valeur(), appartenance.utilisateur().valeur(), appartenance.organisation().valeur());
    }

    @Override
    @Transactional
    public void retirer(LocataireId locataire, UtilisateurId utilisateur) {
        portee.appliquer(locataire);
        depot.supprimer(locataire.valeur(), utilisateur.valeur());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<OrganisationPartenaireId> organisationDe(LocataireId locataire, UtilisateurId utilisateur) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndUtilisateurId(locataire.valeur(), utilisateur.valeur()).map(AppartenanceOrganisationJpa::partenaireId)
                .map(OrganisationPartenaireId::new);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<OrganisationPartenaireId> organisationDuSujet(LocataireId locataire, String sujet) {
        portee.appliquer(locataire);
        return depot.partenaireDuSujet(locataire.valeur(), sujet).map(OrganisationPartenaireId::new);
    }
}
