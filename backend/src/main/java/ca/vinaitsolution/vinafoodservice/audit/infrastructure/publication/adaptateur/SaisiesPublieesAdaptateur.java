package ca.vinaitsolution.vinafoodservice.audit.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.audit.application.port.SaisiesPubliees;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.SaisiePublieeVue;
import ca.vinaitsolution.vinafoodservice.audit.domaine.valeur.TraceSaisie;
import ca.vinaitsolution.vinafoodservice.audit.infrastructure.persistance.adaptateur.TracesSaisiesAdaptateur;
import ca.vinaitsolution.vinafoodservice.audit.infrastructure.persistance.jpa.TraceSaisieJpa;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Saisies tracées de plusieurs sites, publiées aux autres modules en une requête HQL (VF-31, VF-34b, EF-62) : par site, de la plus
 * ancienne à la plus récente ; une de plus que la borne signale le dépassement. Un site mal formé ne rend rien.
 */
@Component
public class SaisiesPublieesAdaptateur implements SaisiesPubliees {

    static final String PUBLIEES = """
            select t from TraceSaisieJpa t where t.locataireId = :locataire and t.siteId in :sites and t.saisieLe >= :depuis
              and t.saisieLe < :avant
            order by t.siteId, t.saisieLe, t.id""";

    private final EntityManager entites;
    private final PorteeLocataire portee;
    private final TracesSaisiesAdaptateur traces;

    public SaisiesPublieesAdaptateur(EntityManager entites, PorteeLocataire portee, TracesSaisiesAdaptateur traces) {
        this.entites = entites;
        this.portee = portee;
        this.traces = traces;
    }

    @Override
    @Transactional(readOnly = true)
    @LectureComposeeBornee(borne = "≤ 200 sites ; par site, ≤ 5 000 saisies")
    public Map<String, List<SaisiePublieeVue>> saisies(LocataireId locataire, Fenetre fenetre) {
        List<UUID> sites = fenetre.sites().stream().flatMap(site -> site(site).stream()).toList();
        if (sites.isEmpty()) {
            return Map.of();
        }
        portee.appliquer(locataire);
        Map<String, List<SaisiePublieeVue>> parSite = entites.createQuery(PUBLIEES, TraceSaisieJpa.class)
                .setParameter("locataire", locataire.valeur()).setParameter("sites", sites).setParameter("depuis", fenetre.depuis())
                .setParameter("avant", fenetre.jusqua()).setMaxResults(SAISIES_MAX * sites.size() + 1).getResultList().stream()
                .map(traces::trace)
                .collect(Collectors.groupingBy(trace -> trace.repere().site().orElseThrow().toString(), LinkedHashMap::new,
                        Collectors.mapping(SaisiesPublieesAdaptateur::vue, Collectors.toList())));
        if (parSite.values().stream().anyMatch(saisies -> saisies.size() > SAISIES_MAX)) {
            throw new IllegalArgumentException("au plus " + SAISIES_MAX + " saisies par site et par lecture");
        }
        return parSite;
    }

    private static SaisiePublieeVue vue(TraceSaisie trace) {
        return new SaisiePublieeVue(trace.nature(), trace.repere().objet(), trace.repere().jour(), trace.valeur(),
                trace.signature().auteur(), trace.signature().le());
    }

    private static Optional<UUID> site(String texte) {
        try {
            return Optional.of(UUID.fromString(texte));
        } catch (IllegalArgumentException malForme) {
            return Optional.empty();
        }
    }
}
