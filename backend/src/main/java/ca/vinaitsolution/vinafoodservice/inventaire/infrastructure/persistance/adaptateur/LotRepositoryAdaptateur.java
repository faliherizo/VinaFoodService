package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.critere.CriteresLots;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.LotsLecture;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.LotLuVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.ImputationsLots;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.Lot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.LotRepository;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Ecriture;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.ImputationLot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.LotId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SoldeLot;
import ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.jpa.ImputationLotJpa;
import ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.jpa.LotJpa;
import ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.mappeur.InventairePersistanceMappeur;
import ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.mappeur.LignesParSiteMappeur;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Lots et imputations dans {@code inventaire.lot} et {@code inventaire.imputation_lot} (ADR 0132) en HQL (ADR 0189) : ajout seul par
 * {@code persist} — le rôle applicatif n'a ni UPDATE ni DELETE —, quantités restantes agrégées par la base, RLS forcée (le tenant est
 * posé à chaque transaction).
 */
@Repository
public class LotRepositoryAdaptateur implements LotRepository, LotsLecture {

    private static final String JOINTURE = " from LotJpa l join ImputationLotJpa i on i.locataireId = l.locataireId and i.lotId = l.id ";
    private static final String COLONNES_LOT = "l.id, l.denreeId, l.uniteId, l.numero, l.peremption, l.lieuId, l.congeleLe, l.creeLe";
    private static final String EN_STOCK = " having sum(i.quantite) > 0";
    private static final String RESTANT = """
            select sum(i.quantite) from ImputationLotJpa i where i.locataireId = :locataire and i.lotId = :lot""";
    private static final String SOLDES = "select l.id, l.peremption, l.creeLe, sum(i.quantite)" + JOINTURE
            + "where l.locataireId = :locataire and l.siteId = :site and l.denreeId = :denree group by l.id, l.peremption, l.creeLe"
            + EN_STOCK;
    /** Lots en stock à échéance de plusieurs sites (VF-34b, ADR 0163) : par site, les {@code :parSite} premiers périmés. */
    private static final String LOTS_A_ECHEANCE_DES_SITES = """
            select r.siteId, r.id, r.denreeId, r.uniteId, r.numero, r.peremption, r.lieuId, r.congeleLe, r.creeLe, r.restant from (
              select l.siteId as siteId, l.id as id, l.denreeId as denreeId, l.uniteId as uniteId, l.numero as numero,
                l.peremption as peremption, l.lieuId as lieuId, l.congeleLe as congeleLe, l.creeLe as creeLe,
                sum(i.quantite) as restant, row_number() over (partition by l.siteId order by l.peremption, l.creeLe, l.id) as rang
              from LotJpa l join ImputationLotJpa i on i.locataireId = l.locataireId and i.lotId = l.id
              where l.locataireId = :locataire and l.siteId in (:sites) and l.peremption <= :horizon
              group by l.siteId, l.id, l.denreeId, l.uniteId, l.numero, l.peremption, l.lieuId, l.congeleLe, l.creeLe
              having sum(i.quantite) > 0) r
            where r.rang <= :parSite order by r.siteId, r.rang""";

    private final EntityManager entites;
    private final PorteeLocataire portee;
    private final GenerateurIdentifiant identifiants;

    public LotRepositoryAdaptateur(EntityManager entites, PorteeLocataire portee, GenerateurIdentifiant identifiants) {
        this.entites = entites;
        this.portee = portee;
        this.identifiants = identifiants;
    }

    @Override
    @Transactional
    public void ajouter(Lot lot) {
        portee.appliquer(lot.creation().locataire());
        LotJpa ligne = InventairePersistanceMappeur.entite(lot);
        entites.persist(ligne);
        entites.flush();
        entites.detach(ligne);
    }

    @Override
    @Transactional
    public void imputer(ImputationsLots imputations) {
        Ecriture ecriture = imputations.ecriture();
        portee.appliquer(ecriture.locataire());
        for (ImputationLot imputation : imputations.imputations()) {
            ImputationLotJpa ligne = InventairePersistanceMappeur.entite(identifiants.nouveau(), ecriture, imputation);
            try {
                entites.persist(ligne);
                entites.flush();
            } catch (ConstraintViolationException lotInconnu) {
                throw new IllegalArgumentException("lot inconnu du tenant : " + imputation.lot().valeur(), lotInconnu);
            }
            entites.detach(ligne);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Lot> lot(LocataireId locataire, LotId lot) {
        portee.appliquer(locataire);
        return Optional.ofNullable(entites.find(LotJpa.class, new LotJpa.Cle(locataire.valeur(), lot.valeur()))).map(InventairePersistanceMappeur::lot);
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal restant(LocataireId locataire, LotId lot) {
        portee.appliquer(locataire);
        return Optional.ofNullable(entites.createQuery(RESTANT, BigDecimal.class).setParameter("locataire", locataire.valeur())
                .setParameter("lot", lot.valeur()).getSingleResult()).orElse(BigDecimal.ZERO);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SoldeLot> soldes(LocataireId locataire, SiteId site, DenreeId denree) {
        portee.appliquer(locataire);
        return entites.createQuery(SOLDES, Object[].class).setParameter("locataire", locataire.valeur()).setParameter("site", site.valeur())
                .setParameter("denree", denree.valeur()).getResultList().stream().map(ligne -> new SoldeLot(new LotId((UUID) ligne[0]),
                        Optional.ofNullable((LocalDate) ligne[1]), (Instant) ligne[2], (BigDecimal) ligne[3])).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<LotLuVue> lots(LocataireId locataire, SiteId site, CriteresLots criteres, Pagination pagination) {
        portee.appliquer(locataire);
        long total = filtrer(entites.createQuery("select count(*) from (select l.id as id" + JOINTURE + "where " + filtre(criteres)
                + " group by l.id" + EN_STOCK + ") enStock", Long.class), locataire, site, criteres).getSingleResult();
        List<LotLuVue> elements = filtrer(entites.createQuery("select " + COLONNES_LOT + ", sum(i.quantite)" + JOINTURE + "where "
                + filtre(criteres) + " group by " + COLONNES_LOT + EN_STOCK + " order by l.peremption asc nulls last, l.creeLe, l.id",
                Object[].class), locataire, site, criteres).setFirstResult(pagination.decalage()).setMaxResults(pagination.taille())
                .getResultList().stream().map(ligne -> lotLu(ligne, 0)).toList();
        return new Page<>(elements, pagination.page(), pagination.taille(), total);
    }

    @Override
    @Transactional(readOnly = true)
    @LectureComposeeBornee(borne = "≤ 200 sites ; par site, les « parSite » (≤ 100) premiers lots à échéance")
    public Map<SiteId, List<LotLuVue>> lotsAEcheance(LocataireId locataire, Set<SiteId> sites, LocalDate auPlusTard, int parSite) {
        if (sites.isEmpty()) {
            return Map.of();
        }
        portee.appliquer(locataire);
        return LignesParSiteMappeur.regrouper(entites.createQuery(LOTS_A_ECHEANCE_DES_SITES, Object[].class)
                .setParameter("locataire", locataire.valeur()).setParameter("sites", LignesParSiteMappeur.identifiants(sites))
                .setParameter("horizon", auPlusTard).setParameter("parSite", parSite).getResultList().stream()
                .map(ligne -> Map.entry(LignesParSiteMappeur.site(ligne[0]), lotLu(ligne, 1))).toList());
    }

    /** Clauses fixes des seuls critères présents ; le numéro est cherché sans égard à la casse, en paramètre. */
    private static String filtre(CriteresLots criteres) {
        return "l.locataireId = :locataire and l.siteId = :site"
                + (criteres.denree().isPresent() ? " and l.denreeId = :denree" : "")
                + (criteres.peremptionAuPlusTard().isPresent() ? " and l.peremption <= :horizon" : "")
                + (criteres.numero().isPresent() ? " and locate(upper(:numero), upper(l.numero)) > 0" : "");
    }

    private static <T> TypedQuery<T> filtrer(TypedQuery<T> requete, LocataireId locataire, SiteId site, CriteresLots criteres) {
        requete.setParameter("locataire", locataire.valeur()).setParameter("site", site.valeur());
        criteres.denree().ifPresent(denree -> requete.setParameter("denree", denree.valeur()));
        criteres.peremptionAuPlusTard().ifPresent(horizon -> requete.setParameter("horizon", horizon));
        criteres.numero().ifPresent(numero -> requete.setParameter("numero", numero));
        return requete;
    }

    /** Colonnes {@link #COLONNES_LOT} puis la quantité restante, à partir de {@code debut}. */
    private static LotLuVue lotLu(Object[] ligne, int debut) {
        return new LotLuVue((UUID) ligne[debut], (UUID) ligne[debut + 1], (UUID) ligne[debut + 2], Optional.ofNullable((String) ligne[debut + 3]),
                Optional.ofNullable((LocalDate) ligne[debut + 4]), Optional.ofNullable((UUID) ligne[debut + 5]),
                Optional.ofNullable((LocalDate) ligne[debut + 6]), (BigDecimal) ligne[debut + 8], (Instant) ligne[debut + 7]);
    }
}
