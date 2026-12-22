package ca.vinaitsolution.vinafoodservice.audit.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.audit.application.critere.CriteresConsultations;
import ca.vinaitsolution.vinafoodservice.audit.application.port.ConsultationLecture;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.ConsultationVue;
import ca.vinaitsolution.vinafoodservice.audit.infrastructure.persistance.jpa.ConsultationSensibleJpa;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Journal des consultations sensibles (MT-09 c) en HQL (ADR 0189), sous la portée du tenant : fragments constants assemblés selon les
 * filtres présents, toute valeur en paramètre nommé ; jours convertis au fuseau de l'horloge ; deux requêtes par page.
 */
@Repository
public class ConsultationLectureAdaptateur implements ConsultationLecture {

    private static final String SOURCE = " from ConsultationSensibleJpa c where c.locataireId = :locataire";
    private static final String ACTEUR = " and c.acteur = :acteur";
    private static final String DEPUIS = " and c.horodatage >= :depuis";
    private static final String AVANT = " and c.horodatage < :avant";
    private static final String PLUS_RECENTES = " order by c.horodatage desc, c.id";

    private final EntityManager entites;
    private final PorteeLocataire portee;
    private final Clock horloge;

    public ConsultationLectureAdaptateur(EntityManager entites, PorteeLocataire portee, Clock horloge) {
        this.entites = entites;
        this.portee = portee;
        this.horloge = horloge;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ConsultationVue> lister(LocataireId locataire, CriteresConsultations criteres, Pagination pagination) {
        portee.appliquer(locataire);
        Map<String, Object> parametres = new HashMap<>(Map.of("locataire", locataire.valeur()));
        StringBuilder filtre = new StringBuilder(SOURCE);
        criteres.acteur().ifPresent(acteur -> ajouter(filtre, ACTEUR, parametres, Map.of("acteur", acteur)));
        criteres.debut().ifPresent(debut -> ajouter(filtre, DEPUIS, parametres,
                Map.of("depuis", debut.atStartOfDay(horloge.getZone()).toInstant())));
        criteres.fin().ifPresent(fin -> ajouter(filtre, AVANT, parametres,
                Map.of("avant", fin.plusDays(1).atStartOfDay(horloge.getZone()).toInstant())));
        long total = lier(entites.createQuery("select count(*)" + filtre, Long.class), parametres).getSingleResult();
        return new Page<>(lier(entites.createQuery("select c" + filtre + PLUS_RECENTES, ConsultationSensibleJpa.class), parametres)
                .setFirstResult(pagination.decalage()).setMaxResults(pagination.taille()).getResultList().stream()
                .map(ConsultationLectureAdaptateur::vue).toList(), pagination.page(), pagination.taille(), total);
    }

    private static void ajouter(StringBuilder filtre, String fragment, Map<String, Object> parametres, Map<String, Object> valeurs) {
        filtre.append(fragment);
        parametres.putAll(valeurs);
    }

    private static <T> TypedQuery<T> lier(TypedQuery<T> requete, Map<String, Object> parametres) {
        parametres.forEach(requete::setParameter);
        return requete;
    }

    private static ConsultationVue vue(ConsultationSensibleJpa jpa) {
        ConsultationSensibleJpa.Detail detail = jpa.detail();
        return new ConsultationVue(jpa.cle().id(), jpa.acteur(), detail.nature(), detail.personneId(), detail.elementId(),
                Optional.ofNullable(detail.motif()), jpa.horodatage());
    }
}
