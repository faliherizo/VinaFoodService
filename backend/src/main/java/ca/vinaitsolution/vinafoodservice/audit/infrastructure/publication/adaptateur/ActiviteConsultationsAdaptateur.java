package ca.vinaitsolution.vinafoodservice.audit.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.audit.application.port.ActiviteConsultations;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.ActiviteActeurVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

/**
 * Activité d'un acteur lue au journal des consultations (ST-12 a) en une requête HQL, sous la portée du tenant ; se joint à la
 * transaction appelante.
 */
@Component
public class ActiviteConsultationsAdaptateur implements ActiviteConsultations {

    static final String ACTIVITE = """
            select count(*), count(distinct c.personneId), min(c.horodatage) from ConsultationSensibleJpa c
            where c.locataireId = :locataire and c.acteur = :acteur and c.nature = :nature and c.horodatage >= :depuis""";

    private final EntityManager entites;
    private final PorteeLocataire portee;

    public ActiviteConsultationsAdaptateur(EntityManager entites, PorteeLocataire portee) {
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public ActiviteActeurVue activite(LocataireId locataire, String acteur, String nature, Instant depuis) {
        portee.appliquer(locataire);
        Object[] ligne = entites.createQuery(ACTIVITE, Object[].class).setParameter("locataire", locataire.valeur())
                .setParameter("acteur", acteur).setParameter("nature", nature).setParameter("depuis", depuis).getSingleResult();
        return new ActiviteActeurVue((Long) ligne[0], (Long) ligne[1], Optional.ofNullable((Instant) ligne[2]));
    }
}
