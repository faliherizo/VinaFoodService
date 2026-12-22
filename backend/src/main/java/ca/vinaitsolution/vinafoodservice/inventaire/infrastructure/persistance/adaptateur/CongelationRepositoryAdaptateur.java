package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.CongelationsLecture;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.CongelationLueVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.Congelation;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.RetraitCongelation;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.CongelationRepository;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.CongelationId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SurplusId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.TypeProduitCongele;
import ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.jpa.CongelationJpa;
import ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.jpa.RetraitCongelationJpa;
import ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.mappeur.InventairePersistanceMappeur;
import ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.mappeur.LignesParSiteMappeur;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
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
 * Registre de congélation et retraits dans {@code inventaire.congelation} et {@code inventaire.retrait_congelation} (ADR 0133) en HQL
 * (ADR 0189) : ajout seul par {@code persist} ; ce qui reste au congélateur se calcule à la lecture (lot congelé, ou quantité moins
 * retraits) ; RLS forcée.
 */
@Repository
public class CongelationRepositoryAdaptateur implements CongelationRepository, CongelationsLecture {

    /** Restant : celui du lot congelé pour une denrée ; la quantité moins les retraits pour un surplus. */
    private static final String RESTANTE = """
            case when c.typeProduit = 'DENREE'
              then (select coalesce(sum(i.quantite), 0) from ImputationLotJpa i where i.locataireId = c.locataireId and i.lotId = c.lotId)
              else c.quantite - (select coalesce(sum(r.quantite), 0) from RetraitCongelationJpa r
                where r.locataireId = c.locataireId and r.congelationId = c.id)
            end""";
    /** Colonnes lues, dans l'ordre de {@link #vue(Object[])}. */
    private static final List<String> COLONNES = List.of("c.id", "c.siteId", "c.typeProduit", "c.nomProduit", "c.denreeId", "c.lotId",
            "l.numero", "c.surplusId", "c.quantite", RESTANTE, "c.uniteId", "c.congeleLe", "c.dureeId", "c.dureeCode",
            "c.utiliserAuPlusTard", "c.lieuId", "c.nomLieu", "c.precisionEmplacement", "c.auteur", "c.enregistreLe");
    private static final String INSCRIPTIONS = " from CongelationJpa c left join LotJpa l on l.locataireId = c.locataireId "
            + "and l.id = c.lotId where c.locataireId = :locataire";
    private static final String DU_SITE = " and c.siteId = :site";
    private static final String AU_CONGELATEUR = " and (" + RESTANTE + ") > 0";
    private static final String ORDRE = "c.utiliserAuPlusTard, c.enregistreLe, c.id";
    /**
     * Inscriptions encore au congélateur de plusieurs sites dont la date limite tombe au plus tard à l'horizon (VF-34b, ADR 0163) :
     * par site, les {@code :parSite} premières à échéance, en une requête.
     */
    private static final String CONGELATIONS_A_ECHEANCE_DES_SITES = """
            select k.id, k.siteId, k.typeProduit, k.nomProduit, k.denreeId, k.lotId, k.numeroLot, k.surplusId, k.quantite, k.restante,
              k.uniteId, k.congeleLe, k.dureeId, k.dureeCode, k.utiliserAuPlusTard, k.lieuId, k.nomLieu, k.precisionEmplacement,
              k.auteur, k.enregistreLe
            from (select c.id as id, c.siteId as siteId, c.typeProduit as typeProduit, c.nomProduit as nomProduit,
                c.denreeId as denreeId, c.lotId as lotId, l.numero as numeroLot, c.surplusId as surplusId, c.quantite as quantite,
                (%1$s) as restante, c.uniteId as uniteId, c.congeleLe as congeleLe, c.dureeId as dureeId, c.dureeCode as dureeCode,
                c.utiliserAuPlusTard as utiliserAuPlusTard, c.lieuId as lieuId, c.nomLieu as nomLieu,
                c.precisionEmplacement as precisionEmplacement, c.auteur as auteur, c.enregistreLe as enregistreLe,
                row_number() over (partition by c.siteId order by %2$s) as rang
              %3$s and c.siteId in (:sites) and c.utiliserAuPlusTard <= :horizon%4$s) k
            where k.rang <= :parSite
            order by k.siteId, k.rang""".formatted(RESTANTE, ORDRE, INSCRIPTIONS, AU_CONGELATEUR);
    private static final String RETIRE = """
            select sum(r.quantite) from RetraitCongelationJpa r where r.locataireId = :locataire and r.congelationId = :congelation""";
    private static final String CONGELE_DU_SURPLUS = """
            select sum(c.quantite) from CongelationJpa c where c.locataireId = :locataire and c.surplusId = :surplus""";

    private final EntityManager entites;
    private final PorteeLocataire portee;

    public CongelationRepositoryAdaptateur(EntityManager entites, PorteeLocataire portee) {
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(Congelation congelation) {
        portee.appliquer(congelation.ecriture().locataire());
        CongelationJpa ligne = InventairePersistanceMappeur.entite(congelation);
        entites.persist(ligne);
        entites.flush();
        entites.detach(ligne);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Congelation> congelation(LocataireId locataire, CongelationId congelation) {
        portee.appliquer(locataire);
        return Optional.ofNullable(entites.find(CongelationJpa.class, new CongelationJpa.Cle(locataire.valeur(), congelation.valeur())))
                .map(InventairePersistanceMappeur::congelation);
    }

    @Override
    @Transactional
    public void retirer(RetraitCongelation retrait) {
        portee.appliquer(retrait.ecriture().locataire());
        RetraitCongelationJpa ligne = InventairePersistanceMappeur.entite(retrait);
        entites.persist(ligne);
        entites.flush();
        entites.detach(ligne);
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal retire(LocataireId locataire, CongelationId congelation) {
        portee.appliquer(locataire);
        return somme(entites.createQuery(RETIRE, BigDecimal.class).setParameter("locataire", locataire.valeur())
                .setParameter("congelation", congelation.valeur()));
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal congeleDuSurplus(LocataireId locataire, SurplusId surplus) {
        portee.appliquer(locataire);
        return somme(entites.createQuery(CONGELE_DU_SURPLUS, BigDecimal.class).setParameter("locataire", locataire.valeur())
                .setParameter("surplus", surplus.valeur()));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CongelationLueVue> congelations(LocataireId locataire, SiteId site, boolean seulementAuCongelateur, Pagination pagination) {
        portee.appliquer(locataire);
        String filtre = INSCRIPTIONS + DU_SITE + (seulementAuCongelateur ? AU_CONGELATEUR : "");
        long total = entites.createQuery("select count(*)" + filtre, Long.class).setParameter("locataire", locataire.valeur())
                .setParameter("site", site.valeur()).getSingleResult();
        List<CongelationLueVue> elements = entites.createQuery("select " + String.join(", ", COLONNES) + filtre + " order by " + ORDRE,
                        Object[].class).setParameter("locataire", locataire.valeur()).setParameter("site", site.valeur())
                .setFirstResult(pagination.decalage()).setMaxResults(pagination.taille()).getResultList().stream()
                .map(CongelationRepositoryAdaptateur::vue).toList();
        return new Page<>(elements, pagination.page(), pagination.taille(), total);
    }

    @Override
    @Transactional(readOnly = true)
    @LectureComposeeBornee(borne = "≤ 200 sites ; par site, les « parSite » (≤ 100) premières inscriptions à échéance")
    public Map<SiteId, List<CongelationLueVue>> congelationsAEcheance(LocataireId locataire, Set<SiteId> sites, LocalDate auPlusTard,
                                                                      int parSite) {
        if (sites.isEmpty()) {
            return Map.of();
        }
        portee.appliquer(locataire);
        return LignesParSiteMappeur.regrouper(entites.createQuery(CONGELATIONS_A_ECHEANCE_DES_SITES, Object[].class)
                .setParameter("locataire", locataire.valeur()).setParameter("sites", LignesParSiteMappeur.identifiants(sites))
                .setParameter("horizon", auPlusTard).setParameter("parSite", parSite).getResultList().stream()
                .map(ligne -> Map.entry(LignesParSiteMappeur.site(ligne[1]), vue(ligne))).toList());
    }

    /** Somme d'aucune ligne : zéro. */
    private static BigDecimal somme(TypedQuery<BigDecimal> requete) {
        return Optional.ofNullable(requete.getSingleResult()).orElse(BigDecimal.ZERO);
    }

    private static CongelationLueVue vue(Object[] ligne) {
        return new CongelationLueVue((UUID) ligne[0],
                new CongelationLueVue.Produit(TypeProduitCongele.valueOf((String) ligne[2]), (String) ligne[3],
                        Optional.ofNullable((UUID) ligne[4]), Optional.ofNullable((UUID) ligne[5]), Optional.ofNullable((String) ligne[6]),
                        Optional.ofNullable((UUID) ligne[7])),
                new CongelationLueVue.Quantites((BigDecimal) ligne[8], (BigDecimal) ligne[9], Optional.ofNullable((UUID) ligne[10])),
                new CongelationLueVue.Conservation((LocalDate) ligne[11], (UUID) ligne[12], (String) ligne[13], (LocalDate) ligne[14]),
                new CongelationLueVue.Emplacement((UUID) ligne[15], (String) ligne[16], Optional.ofNullable((String) ligne[17])),
                new CongelationLueVue.Trace((String) ligne[18], (Instant) ligne[19]));
    }
}
