package ca.vinaitsolution.vinafoodservice.audit.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.audit.application.critere.CriteresJournal;
import ca.vinaitsolution.vinafoodservice.audit.application.port.JournalConfigurationLecture;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.EntreeJournalVue;
import ca.vinaitsolution.vinafoodservice.audit.infrastructure.persistance.jpa.EntreeJournalConfigurationJpa;
import ca.vinaitsolution.vinafoodservice.audit.infrastructure.persistance.mappeur.AuditPersistanceMappeur;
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
 * Lectures du journal (MT-05) en HQL (ADR 0189) : filtres, versions d'un objet, chaîne par rang ; fragments constants assemblés selon
 * les filtres présents, toute valeur en paramètre nommé ; jours convertis au fuseau de l'horloge ; deux requêtes par page.
 */
@Repository
public class JournalConfigurationLectureAdaptateur implements JournalConfigurationLecture {

    static final String SOURCE = " from EntreeJournalConfigurationJpa e where e.cle.locataireId = :locataire";
    /** La famille elle-même ou l'une de ses sous-familles : préfixe « famille. », jokers de {@code like} neutralisés. */
    static final String FAMILLE = " and (e.famille = :famille or e.famille like :prefixe escape '!')";
    static final String OBJET = " and e.objet = :objet";
    static final String ACTEUR = " and e.acteur = :acteur";
    static final String DEPUIS = " and e.horodatage >= :depuis";
    static final String AVANT = " and e.horodatage < :avant";
    static final String VERSIONS = " and e.famille = :famille and e.objet = :objet";
    static final String VERSION = VERSIONS + " and e.version = :version";
    static final String PLUS_RECENTS = " order by e.cle.rang desc";
    static final String PAR_VERSION = " order by e.version desc";
    static final String PAR_RANG = " order by e.cle.rang";

    private final EntityManager entites;
    private final PorteeLocataire portee;
    private final AuditPersistanceMappeur mappeur;
    private final Clock horloge;

    public JournalConfigurationLectureAdaptateur(EntityManager entites, PorteeLocataire portee, AuditPersistanceMappeur mappeur,
                                                 Clock horloge) {
        this.entites = entites;
        this.portee = portee;
        this.mappeur = mappeur;
        this.horloge = horloge;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<EntreeJournalVue> lister(LocataireId locataire, CriteresJournal criteres, Pagination pagination) {
        Map<String, Object> parametres = new HashMap<>(Map.of("locataire", locataire.valeur()));
        StringBuilder filtre = new StringBuilder(SOURCE);
        criteres.famille().ifPresent(famille -> ajouter(filtre, FAMILLE, parametres, Map.of("famille", famille,
                "prefixe", famille.replace("!", "!!").replace("%", "!%").replace("_", "!_") + ".%")));
        criteres.objet().ifPresent(objet -> ajouter(filtre, OBJET, parametres, Map.of("objet", objet)));
        criteres.acteur().ifPresent(acteur -> ajouter(filtre, ACTEUR, parametres, Map.of("acteur", acteur)));
        criteres.debut().ifPresent(debut -> ajouter(filtre, DEPUIS, parametres,
                Map.of("depuis", debut.atStartOfDay(horloge.getZone()).toInstant())));
        criteres.fin().ifPresent(fin -> ajouter(filtre, AVANT, parametres,
                Map.of("avant", fin.plusDays(1).atStartOfDay(horloge.getZone()).toInstant())));
        return page(locataire, filtre.toString(), PLUS_RECENTS, new Lot(parametres, pagination));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<EntreeJournalVue> versions(LocataireId locataire, String famille, String objet, Pagination pagination) {
        return page(locataire, SOURCE + VERSIONS, PAR_VERSION,
                new Lot(Map.of("locataire", locataire.valeur(), "famille", famille, "objet", objet), pagination));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<EntreeJournalVue> version(LocataireId locataire, String famille, String objet, int version) {
        portee.appliquer(locataire);
        return lier(entites.createQuery("select e" + SOURCE + VERSION, EntreeJournalConfigurationJpa.class),
                Map.of("locataire", locataire.valeur(), "famille", famille, "objet", objet, "version", version)).setMaxResults(1)
                .getResultList().stream().findFirst().map(this::vue);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<EntreeJournalVue> chaine(LocataireId locataire, Pagination pagination) {
        return page(locataire, SOURCE, PAR_RANG, new Lot(Map.of("locataire", locataire.valeur()), pagination));
    }

    /** Paramètres du filtre et page demandée. */
    private record Lot(Map<String, Object> parametres, Pagination pagination) {
    }

    private Page<EntreeJournalVue> page(LocataireId locataire, String filtre, String ordre, Lot lot) {
        portee.appliquer(locataire);
        long total = lier(entites.createQuery("select count(*)" + filtre, Long.class), lot.parametres()).getSingleResult();
        return new Page<>(lier(entites.createQuery("select e" + filtre + ordre, EntreeJournalConfigurationJpa.class), lot.parametres())
                .setFirstResult(lot.pagination().decalage()).setMaxResults(lot.pagination().taille()).getResultList().stream().map(this::vue)
                .toList(), lot.pagination().page(), lot.pagination().taille(), total);
    }

    private static void ajouter(StringBuilder filtre, String fragment, Map<String, Object> parametres, Map<String, Object> valeurs) {
        filtre.append(fragment);
        parametres.putAll(valeurs);
    }

    private static <T> TypedQuery<T> lier(TypedQuery<T> requete, Map<String, Object> parametres) {
        parametres.forEach(requete::setParameter);
        return requete;
    }

    private EntreeJournalVue vue(EntreeJournalConfigurationJpa jpa) {
        EntreeJournalConfigurationJpa.Champs champs = jpa.champs();
        EntreeJournalConfigurationJpa.Suite suite = jpa.suite();
        return new EntreeJournalVue(jpa.cle().rang(), champs.horodatage(), champs.acteur(), champs.domaine(), suite.objet(),
                suite.version(), mappeur.contenu(suite.contenu()), new EntreeJournalVue.Chainage(suite.empreintePrecedente(),
                suite.empreinte()));
    }
}
