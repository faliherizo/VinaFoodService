package ca.vinaitsolution.vinafoodservice.audit.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.audit.application.critere.CriteresSaisies;
import ca.vinaitsolution.vinafoodservice.audit.application.port.TracesSaisiesLecture;
import ca.vinaitsolution.vinafoodservice.audit.domaine.port.TracesSaisiesRepository;
import ca.vinaitsolution.vinafoodservice.audit.domaine.valeur.TraceSaisie;
import ca.vinaitsolution.vinafoodservice.audit.infrastructure.persistance.jpa.ConsultationSensibleJpa;
import ca.vinaitsolution.vinafoodservice.audit.infrastructure.persistance.jpa.TraceSaisieJpa;
import ca.vinaitsolution.vinafoodservice.audit.infrastructure.persistance.mappeur.AuditPersistanceMappeur;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Journal des saisies (EF-62, ADR 0156) en JPA et HQL (ADR 0189) : ajout seul (SELECT, INSERT accordés), lecture filtrée et paginée
 * (fragments constants, valeurs en paramètres nommés) ; jours convertis au fuseau de l'horloge. Une portée vide ne lit rien.
 */
@Repository
public class TracesSaisiesAdaptateur implements TracesSaisiesRepository, TracesSaisiesLecture {

    static final String SOURCE = " from TraceSaisieJpa t where t.locataireId = :locataire";
    static final String NATURE = " and t.nature = :nature";
    static final String SITE = " and t.siteId = :site";
    static final String OBJET = " and t.objet = :objet";
    static final String DEPUIS = " and t.saisieLe >= :depuis";
    static final String AVANT = " and t.saisieLe < :avant";
    static final String PORTEE = " and t.siteId in :sites";
    static final String PLUS_RECENTES = " order by t.saisieLe desc, t.id desc";

    private final EntityManager entites;
    private final PorteeLocataire portee;
    private final Outils outils;

    /** Conversion du contenu JSON et fuseau des jours. */
    public record Outils(JsonMapper json, AuditPersistanceMappeur mappeur, Clock horloge) {
    }

    public TracesSaisiesAdaptateur(EntityManager entites, PorteeLocataire portee, Outils outils) {
        this.entites = entites;
        this.portee = portee;
        this.outils = outils;
    }

    @Override
    @Transactional
    public void ajouter(LocataireId locataire, TraceSaisie trace) {
        portee.appliquer(locataire);
        entites.persist(new TraceSaisieJpa(new ConsultationSensibleJpa.Cle(locataire.valeur(), trace.id()),
                new TraceSaisieJpa.Repere(trace.nature(), trace.repere().objet(), trace.repere().site().orElse(null),
                        trace.repere().jour().orElse(null)),
                new TraceSaisieJpa.Saisie(trace.valeur().orElse(null), outils.json().writeValueAsString(trace.contenu())),
                new TraceSaisieJpa.Signature(trace.signature().auteur().sujet(), trace.signature().le())));
        entites.flush();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<TraceSaisie> lister(LocataireId locataire, CriteresSaisies criteres, Pagination pagination) {
        if (criteres.portee().filter(Set::isEmpty).isPresent()) {
            return new Page<>(List.of(), pagination.page(), pagination.taille(), 0);
        }
        Map<String, Object> parametres = new HashMap<>(Map.of("locataire", locataire.valeur()));
        StringBuilder filtre = new StringBuilder(SOURCE);
        criteres.nature().ifPresent(nature -> ajouter(filtre, NATURE, parametres, Map.of("nature", nature)));
        criteres.site().ifPresent(site -> ajouter(filtre, SITE, parametres, Map.of("site", site)));
        criteres.objet().ifPresent(objet -> ajouter(filtre, OBJET, parametres, Map.of("objet", objet)));
        criteres.debut().ifPresent(debut -> ajouter(filtre, DEPUIS, parametres, Map.of("depuis", debutDu(debut))));
        criteres.fin().ifPresent(fin -> ajouter(filtre, AVANT, parametres, Map.of("avant", debutDu(fin.plusDays(1)))));
        criteres.portee().ifPresent(sites -> ajouter(filtre, PORTEE, parametres, Map.of("sites", List.copyOf(sites))));
        portee.appliquer(locataire);
        long total = lier(entites.createQuery("select count(*)" + filtre, Long.class), parametres).getSingleResult();
        return new Page<>(lier(entites.createQuery("select t" + filtre + PLUS_RECENTES, TraceSaisieJpa.class), parametres)
                .setFirstResult(pagination.decalage()).setMaxResults(pagination.taille()).getResultList().stream().map(this::trace).toList(),
                pagination.page(), pagination.taille(), total);
    }

    private Instant debutDu(LocalDate jour) {
        return jour.atStartOfDay(outils.horloge().getZone()).toInstant();
    }

    private static void ajouter(StringBuilder filtre, String fragment, Map<String, Object> parametres, Map<String, Object> valeurs) {
        filtre.append(fragment);
        parametres.putAll(valeurs);
    }

    private static <T> TypedQuery<T> lier(TypedQuery<T> requete, Map<String, Object> parametres) {
        parametres.forEach(requete::setParameter);
        return requete;
    }

    /** Ligne de {@code audit.trace_saisie} vers la trace du domaine (aussi lue par la publication aux autres modules). */
    public TraceSaisie trace(TraceSaisieJpa jpa) {
        TraceSaisieJpa.Repere repere = jpa.repere();
        TraceSaisieJpa.Signature signature = jpa.signature();
        return new TraceSaisie(jpa.id(), repere.nature(), new TraceSaisie.Repere(repere.objet(), Optional.ofNullable(repere.siteId()),
                Optional.ofNullable(repere.jour())), Optional.ofNullable(jpa.saisie().valeur()),
                outils.mappeur().contenu(jpa.saisie().contenu()), new TraceSaisie.Signature(new Acteur(signature.auteur()), signature.le()));
    }
}
