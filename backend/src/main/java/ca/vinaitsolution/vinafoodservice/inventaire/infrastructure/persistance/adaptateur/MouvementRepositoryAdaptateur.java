package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.DecoupageParLots;
import ca.vinaitsolution.vinafoodservice.inventaire.application.critere.CriteresMouvements;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.MouvementsLecture;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.BilanLuVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.MouvementLuVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.PositionVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.StockSiteVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.MouvementInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.MouvementRepository;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.NatureMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.OrigineMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Position;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PriseId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.TypeOrigine;
import ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.depot.MouvementDepot;
import ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.jpa.MouvementJpa;
import ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.mappeur.InventairePersistanceMappeur;
import ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.mappeur.LignesParSiteMappeur;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Journal des mouvements dans {@code inventaire.mouvement} (ADR 0123) en HQL (ADR 0189) : ajout seul par {@code persist} — le rôle
 * applicatif n'a d'ailleurs ni UPDATE ni DELETE sur la table —, positions et bilans agrégés par la base, lus par projections ; RLS
 * forcée (le tenant est posé à chaque transaction).
 */
@Repository
public class MouvementRepositoryAdaptateur implements MouvementRepository, MouvementsLecture {

    /** Sommes du journal par denrée et coût du dernier mouvement entrant (entrée, transfert entrant), égalité tranchée par l'identifiant. */
    private static final String POSITIONS = """
            select m.denreeId, sum(m.quantite), sum(m.valeur),
              (select e.coutUnitaire from MouvementJpa e
                where e.locataireId = :locataire and e.siteId = :site and e.denreeId = m.denreeId
                  and (e.nature = 'ENTREE' or (e.nature = 'TRANSFERT' and e.quantite > 0))
                order by e.survenuLe desc, e.id desc limit 1)
            from MouvementJpa m where m.locataireId = :locataire and m.siteId = :site""";
    private static final String GROUPE_DENREE = " group by m.denreeId";
    private static final String SOMMES = "select m.denreeId, sum(m.quantite), sum(m.valeur) from MouvementJpa m "
            + "where m.locataireId = :locataire and m.siteId = :site";
    private static final String SOMMES_DES_SITES = """
            select m.siteId, m.denreeId, sum(m.quantite), sum(m.valeur) from MouvementJpa m
            where m.locataireId = :locataire and m.siteId in (:sites) group by m.siteId, m.denreeId""";
    private static final String STOCKS = """
            select p.siteId, sum(p.valeur), count(case when p.quantite <> 0 then 1 end)
            from (select m.siteId as siteId, m.denreeId as denreeId, sum(m.quantite) as quantite, sum(m.valeur) as valeur
                  from MouvementJpa m where m.locataireId = :locataire group by m.siteId, m.denreeId) p
            group by p.siteId""";
    private static final String COLONNES_MOUVEMENT = "select m.id, m.nature, m.denreeId, m.quantite, m.uniteId, m.coutUnitaire, "
            + "m.valeur, m.motifId, m.commentaire, m.origineType, m.origineId, m.auteur, m.survenuLe";
    private static final String BILAN = "select m.denreeId, m.nature, sign(m.quantite), sum(m.quantite), sum(m.valeur)";
    private static final String GROUPE_BILAN = " group by m.denreeId, m.nature, sign(m.quantite)";
    private static final String VALEUR_ECARTS = """
            select sum(m.valeur) from MouvementJpa m
            where m.locataireId = :locataire and m.origineType = :type and m.origineId = :prise""";
    private static final String EXISTE_ORIGINE = """
            select 1 from MouvementJpa m where m.locataireId = :locataire and m.siteId = :site and m.origineType = :type
              and m.origineId = :origine and m.denreeId = :denree""";
    /** Un mouvement d'une autre origine, ou sans origine (saisie directe) : le site est en exploitation (VF-49). */
    private static final String MOUVEMENT_HORS_ORIGINE = """
            select 1 from MouvementJpa m where m.locataireId = :locataire and m.siteId = :site
              and (m.origineType is null or m.origineType <> :type)""";

    private final EntityManager entites;
    private final MouvementDepot depot;
    private final PorteeLocataire portee;

    public MouvementRepositoryAdaptateur(EntityManager entites, MouvementDepot depot, PorteeLocataire portee) {
        this.entites = entites;
        this.depot = depot;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(MouvementInventaire mouvement) {
        portee.appliquer(mouvement.ecriture().locataire());
        MouvementJpa ligne = InventairePersistanceMappeur.entite(mouvement);
        entites.persist(ligne);
        entites.flush();
        entites.detach(ligne);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existe(LocataireId locataire, SiteId site, OrigineMouvement origine, DenreeId denree) {
        portee.appliquer(locataire);
        return !entites.createQuery(EXISTE_ORIGINE, Integer.class).setParameter("locataire", locataire.valeur())
                .setParameter("site", site.valeur()).setParameter("type", origine.type().name()).setParameter("origine", origine.id())
                .setParameter("denree", denree.valeur()).setMaxResults(1).getResultList().isEmpty();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean aUnMouvementHors(LocataireId locataire, SiteId site, TypeOrigine origine) {
        portee.appliquer(locataire);
        return !entites.createQuery(MOUVEMENT_HORS_ORIGINE, Integer.class).setParameter("locataire", locataire.valeur())
                .setParameter("site", site.valeur()).setParameter("type", origine.name()).setMaxResults(1).getResultList().isEmpty();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Instant> premierMouvement(LocataireId locataire, SiteId site) {
        portee.appliquer(locataire);
        return depot.premierMouvement(locataire.valeur(), site.valeur());
    }

    @Override
    @Transactional(readOnly = true)
    public Position position(LocataireId locataire, SiteId site, DenreeId denree) {
        portee.appliquer(locataire);
        return duSite(POSITIONS + " and m.denreeId = :denree" + GROUPE_DENREE, locataire, site).setParameter("denree", denree.valeur())
                .getResultList().stream().findFirst().map(MouvementRepositoryAdaptateur::position).orElse(Position.VIDE);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<DenreeId, Position> positions(LocataireId locataire, SiteId site) {
        portee.appliquer(locataire);
        return duSite(POSITIONS + GROUPE_DENREE, locataire, site).getResultList().stream()
                .collect(Collectors.toMap(ligne -> new DenreeId((UUID) ligne[0]), MouvementRepositoryAdaptateur::position));
    }

    @Override
    @Transactional(readOnly = true)
    @ReferentielBorne
    public List<PositionVue> positionsDuSite(LocataireId locataire, SiteId site) {
        portee.appliquer(locataire);
        return duSite(SOMMES + GROUPE_DENREE, locataire, site).getResultList().stream().map(ligne -> positionVue(ligne, 0)).toList();
    }

    @Override
    @Transactional(readOnly = true)
    @LectureComposeeBornee(borne = "≤ 200 sites ; par site, ≤ 6 000 positions (catalogue)")
    public Map<SiteId, List<PositionVue>> positionsDesSites(LocataireId locataire, Set<SiteId> sites) {
        if (sites.isEmpty()) {
            return Map.of();
        }
        portee.appliquer(locataire);
        return LignesParSiteMappeur.regrouper(entites.createQuery(SOMMES_DES_SITES, Object[].class)
                .setParameter("locataire", locataire.valeur()).setParameter("sites", LignesParSiteMappeur.identifiants(sites))
                .getResultList().stream().map(ligne -> Map.entry(LignesParSiteMappeur.site(ligne[0]), positionVue(ligne, 1))).toList());
    }

    @Override
    @Transactional(readOnly = true)
    @ReferentielBorne
    public List<StockSiteVue> stocks(LocataireId locataire) {
        portee.appliquer(locataire);
        return entites.createQuery(STOCKS, Object[].class).setParameter("locataire", locataire.valeur()).getResultList().stream()
                .map(ligne -> new StockSiteVue((UUID) ligne[0], (BigDecimal) ligne[1], ((Number) ligne[2]).longValue())).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<MouvementLuVue> mouvements(LocataireId locataire, SiteId site, CriteresMouvements criteres, Pagination pagination) {
        portee.appliquer(locataire);
        long total = filtrer(entites.createQuery("select count(*)" + filtre(criteres), Long.class), locataire, site, criteres)
                .getSingleResult();
        List<MouvementLuVue> elements = filtrer(entites.createQuery(COLONNES_MOUVEMENT + filtre(criteres)
                        + " order by m.survenuLe desc, m.id desc", Object[].class), locataire, site, criteres)
                .setFirstResult(pagination.decalage()).setMaxResults(pagination.taille()).getResultList().stream()
                .map(MouvementRepositoryAdaptateur::mouvement).toList();
        return new Page<>(elements, pagination.page(), pagination.taille(), total);
    }

    @Override
    @Transactional(readOnly = true)
    @LectureComposeeBornee(borne = "période ≤ 366 jours ; ≤ 6 000 denrées × 6 natures × 2 signes")
    public List<BilanLuVue> bilan(LocataireId locataire, SiteId site, CriteresMouvements criteres) {
        portee.appliquer(locataire);
        return filtrer(entites.createQuery(BILAN + filtre(criteres) + GROUPE_BILAN, Object[].class), locataire, site, criteres)
                .getResultList().stream().map(ligne -> new BilanLuVue((UUID) ligne[0], NatureMouvement.valueOf((String) ligne[1]),
                        ((Number) ligne[2]).intValue(), (BigDecimal) ligne[3], (BigDecimal) ligne[4])).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<BigDecimal> valeurDesEcarts(LocataireId locataire, PriseId prise) {
        portee.appliquer(locataire);
        return Optional.ofNullable(entites.createQuery(VALEUR_ECARTS, BigDecimal.class).setParameter("locataire", locataire.valeur())
                .setParameter("type", TypeOrigine.PRISE.name()).setParameter("prise", prise.valeur()).getSingleResult());
    }

    @Override
    @Transactional(readOnly = true)
    @ReferentielBorne
    public List<PositionVue> positionsDesDenrees(LocataireId locataire, SiteId site, Set<DenreeId> denrees) {
        if (denrees.isEmpty()) {
            return List.of();
        }
        portee.appliquer(locataire);
        return DecoupageParLots.lots(denrees.stream().map(DenreeId::valeur).toList()).stream()
                .flatMap(lot -> duSite(SOMMES + " and m.denreeId in (:denrees)" + GROUPE_DENREE, locataire, site)
                        .setParameter("denrees", lot).getResultList().stream())
                .map(ligne -> positionVue(ligne, 0)).toList();
    }

    private TypedQuery<Object[]> duSite(String requete, LocataireId locataire, SiteId site) {
        return entites.createQuery(requete, Object[].class).setParameter("locataire", locataire.valeur()).setParameter("site", site.valeur());
    }

    /** Clauses fixes des seuls critères présents : aucune valeur dans le texte, une borne absente n'est pas une clause. */
    private static String filtre(CriteresMouvements criteres) {
        return " from MouvementJpa m where m.locataireId = :locataire and m.siteId = :site"
                + (criteres.denree().isPresent() ? " and m.denreeId = :denree" : "")
                + (criteres.du().isPresent() ? " and m.survenuLe >= :du" : "")
                + (criteres.au().isPresent() ? " and m.survenuLe < :au" : "");
    }

    private static <T> TypedQuery<T> filtrer(TypedQuery<T> requete, LocataireId locataire, SiteId site, CriteresMouvements criteres) {
        requete.setParameter("locataire", locataire.valeur()).setParameter("site", site.valeur());
        criteres.denree().ifPresent(denree -> requete.setParameter("denree", denree.valeur()));
        criteres.du().ifPresent(du -> requete.setParameter("du", du));
        criteres.au().ifPresent(au -> requete.setParameter("au", au));
        return requete;
    }

    private static Position position(Object[] ligne) {
        return new Position((BigDecimal) ligne[1], (BigDecimal) ligne[2], Optional.ofNullable((BigDecimal) ligne[3]));
    }

    private static PositionVue positionVue(Object[] ligne, int debut) {
        return new PositionVue((UUID) ligne[debut], (BigDecimal) ligne[debut + 1], (BigDecimal) ligne[debut + 2]);
    }

    private static MouvementLuVue mouvement(Object[] ligne) {
        Optional<OrigineMouvement> origine = Optional.ofNullable((String) ligne[9])
                .map(type -> new OrigineMouvement(TypeOrigine.valueOf(type), (UUID) ligne[10]));
        return new MouvementLuVue((UUID) ligne[0], NatureMouvement.valueOf((String) ligne[1]), (UUID) ligne[2], (BigDecimal) ligne[3],
                (UUID) ligne[4], (BigDecimal) ligne[5], (BigDecimal) ligne[6], Optional.ofNullable((UUID) ligne[7]),
                Optional.ofNullable((String) ligne[8]), origine, (String) ligne[11], (Instant) ligne[12]);
    }
}
