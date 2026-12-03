package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.InvitationRattachement;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.InvitationRepository;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot.InvitationDepot;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.InvitationJpa;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.mappeur.IdentiteExterneMappeur;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Repository
public class InvitationRepositoryAdaptateur implements InvitationRepository {

    private final InvitationDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public InvitationRepositoryAdaptateur(InvitationDepot depot, EntityManager entites, PorteeLocataire portee) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(InvitationRattachement invitation) {
        portee.appliquer(invitation.locataire());
        depot.retirerDuCompte(invitation.locataire().valeur(), invitation.utilisateur().valeur());
        entites.persist(new InvitationJpa(invitation));
        entites.flush();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<InvitationRattachement> parEmpreinte(LocataireId locataire, String empreinte) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndEmpreinte(locataire.valeur(), empreinte).map(IdentiteExterneMappeur::invitation);
    }

    @Override
    @Transactional
    public boolean consommer(InvitationRattachement invitation) {
        portee.appliquer(invitation.locataire());
        return depot.consommer(invitation.locataire().valeur(), invitation.empreinte()) == 1;
    }
}
