package ca.vinaitsolution.vinafoodservice.audit.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.audit.domaine.entite.ConsultationSensible;
import ca.vinaitsolution.vinafoodservice.audit.domaine.port.ConsultationSensibleRepository;
import ca.vinaitsolution.vinafoodservice.audit.domaine.valeur.Consultation;
import ca.vinaitsolution.vinafoodservice.audit.infrastructure.persistance.jpa.ConsultationSensibleJpa;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/** Insertion seule ; le rôle applicatif n'a pas le droit UPDATE/DELETE sur la table (preuve inaltérable). */
@Repository
public class ConsultationSensibleRepositoryAdaptateur implements ConsultationSensibleRepository {

    private final EntityManager entites;
    private final PorteeLocataire portee;

    public ConsultationSensibleRepositoryAdaptateur(EntityManager entites, PorteeLocataire portee) {
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(ConsultationSensible consultation) {
        portee.appliquer(consultation.locataire());
        Consultation detail = consultation.consultation();
        entites.persist(new ConsultationSensibleJpa(new ConsultationSensibleJpa.Cle(consultation.locataire().valeur(),
                consultation.id().valeur()), consultation.acteur().sujet(), new ConsultationSensibleJpa.Detail(detail.nature().name(),
                detail.personne(), detail.element(), detail.motif().orElse(null)), detail.moment()));
        entites.flush();
    }
}
