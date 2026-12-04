package ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.ResumeQuarantaine;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ResumeQuarantaineVue;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Résumé de la quarantaine du tenant, en une agrégation sur les compteurs tenus par chaque liste. */
@Component
public class ResumeQuarantaineAdaptateur implements ResumeQuarantaine {

    private static final String RESUME = "select coalesce(sum(l.enQuarantaine), 0),"
            + " coalesce(sum(case when l.etat = 'EN_EXAMEN' then 1 else 0 end), 0),"
            + " coalesce(sum(case when l.etat = 'REJETEE' then 1 else 0 end), 0)"
            + " from ListePrixJpa l where l.locataireId = :locataire";

    private final EntityManager entites;
    private final PorteeLocataire portee;

    public ResumeQuarantaineAdaptateur(EntityManager entites, PorteeLocataire portee) {
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public ResumeQuarantaineVue resume(LocataireId locataire) {
        portee.appliquer(locataire);
        Object[] totaux = entites.createQuery(RESUME, Object[].class).setParameter("locataire", locataire.valeur())
                .getSingleResult();
        return new ResumeQuarantaineVue(((Number) totaux[0]).longValue(), ((Number) totaux[1]).longValue(),
                ((Number) totaux[2]).longValue());
    }
}
