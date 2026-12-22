package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.PertesStockPubliees;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.PerteStockPublieeVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.NatureMouvement;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Implémente le port publié : le stock qui précède chaque mouvement est la somme glissante des mouvements antérieurs de la même
 * denrée au site (ordre de survenue, puis identifiant) ; une perte de la période qui le dépasse est rendue. Requête HQL au texte fixe
 * et paramétrée (ADR 0189) ; la RLS isole le tenant, la requête le filtre aussi.
 */
@Component
public class PertesStockPublieesAdaptateur implements PertesStockPubliees {

    /**
     * Stock avant chaque mouvement : somme cumulée de la denrée au site, ordre total (survenue, identifiant), moins le mouvement
     * lui-même — la même valeur que le cadre {@code ROWS BETWEEN UNBOUNDED PRECEDING AND 1 PRECEDING}, sans cadre explicite.
     */
    static final String PERTES = """
            select m.siteId, m.id, m.denreeId, m.survenuLe, m.quantite, m.stockAvant from (
              select x.siteId as siteId, x.id as id, x.denreeId as denreeId, x.nature as nature, x.quantite as quantite,
                x.survenuLe as survenuLe,
                sum(x.quantite) over (partition by x.siteId, x.denreeId order by x.survenuLe, x.id) - x.quantite as stockAvant
              from MouvementJpa x where x.locataireId = :locataire and x.siteId in (:sites) and x.survenuLe < :jusqua) m
            where m.nature = :perte and m.survenuLe >= :depuis and m.quantite + m.stockAvant < 0
            order by m.siteId, m.survenuLe, m.id""";

    private final EntityManager entites;
    private final PorteeLocataire portee;

    public PertesStockPublieesAdaptateur(EntityManager entites, PorteeLocataire portee) {
        this.entites = entites;
        this.portee = portee;
    }

    /** Perte lue et son site. */
    private record Lue(UUID site, PerteStockPublieeVue perte) {
    }

    @Override
    @Transactional(readOnly = true)
    @LectureComposeeBornee(borne = "≤ 200 sites ; cumul des mouvements de chaque denrée jusqu'à la fin de la période ; ≤ 20 000 pertes")
    public Map<UUID, List<PerteStockPublieeVue>> pertesSuperieuresAuStock(LocataireId locataire, Demande demande) {
        if (demande.sites().isEmpty()) {
            return Map.of();
        }
        portee.appliquer(locataire);
        List<Lue> lues = entites.createQuery(PERTES, Object[].class).setParameter("locataire", locataire.valeur())
                .setParameter("sites", List.copyOf(demande.sites())).setParameter("perte", NatureMouvement.PERTE.name())
                .setParameter("depuis", demande.depuis()).setParameter("jusqua", demande.jusqua()).setMaxResults(PERTES_MAX + 1)
                .getResultList().stream().map(PertesStockPublieesAdaptateur::lue).toList();
        if (lues.size() > PERTES_MAX) {
            throw new IllegalArgumentException("au plus " + PERTES_MAX + " pertes par lecture");
        }
        return lues.stream().collect(Collectors.groupingBy(Lue::site, LinkedHashMap::new, Collectors.mapping(Lue::perte,
                Collectors.toList())));
    }

    private static Lue lue(Object[] ligne) {
        return new Lue((UUID) ligne[0], new PerteStockPublieeVue((UUID) ligne[1], (UUID) ligne[2], (Instant) ligne[3],
                ((BigDecimal) ligne[4]).negate(), (BigDecimal) ligne[5]));
    }
}
