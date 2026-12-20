package ca.vinaitsolution.vinafoodservice.audit.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.audit.domaine.entite.ConsultationSensible;
import ca.vinaitsolution.vinafoodservice.audit.domaine.port.ConsultationSensibleRepository;
import ca.vinaitsolution.vinafoodservice.audit.domaine.valeur.Consultation;
import ca.vinaitsolution.vinafoodservice.audit.infrastructure.persistance.sql.ConsultationSensibleSql;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;

/** Insertion seule ; le rôle applicatif n'a pas le droit UPDATE/DELETE sur la table (preuve inaltérable). */
@Repository
public class ConsultationSensibleRepositoryAdaptateur implements ConsultationSensibleRepository {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public ConsultationSensibleRepositoryAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(ConsultationSensible consultation) {
        portee.appliquer(consultation.locataire());
        Consultation detail = consultation.consultation();
        jdbc.sql(ConsultationSensibleSql.INSERTION)
                .param("locataire", consultation.locataire().valeur()).param("id", consultation.id().valeur())
                .param("acteur", consultation.acteur().sujet()).param("nature", detail.nature().name())
                .param("personne", detail.personne()).param("element", detail.element())
                .param("motif", detail.motif().orElse(null)).param("horodatage", Timestamp.from(detail.moment()))
                .update();
    }
}
