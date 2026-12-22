package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.ViolationUnicite;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.PrisesLecture;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.DernierComptageVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.LigneLueVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.PriseLueVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.LigneComptage;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.PriseInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.PriseDejaEnCours;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.PriseTerminee;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.PriseInventaireRepository;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Comptage;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Ecart;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.EtatPrise;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PeriodiciteId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PriseId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.jpa.LigneComptageJpa;
import ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.jpa.PriseJpa;
import ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.mappeur.InventairePersistanceMappeur;
import ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.mappeur.LignesParSiteMappeur;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Prises d'inventaire dans {@code inventaire.prise} et {@code inventaire.ligne_comptage} en HQL (ADR 0189), RLS forcée. Une seule prise
 * en cours par site (index unique partiel) ; une prise terminée et ses lignes sont immuables (déclencheur de la base). Écritures par
 * {@code persist}, {@code insert … on conflict do update} et {@code update} conditionnel, sur les seules colonnes accordées.
 */
@Repository
public class PriseInventaireRepositoryAdaptateur implements PriseInventaireRepository, PrisesLecture {

    private static final String EN_COURS = EtatPrise.EN_COURS.name();
    private static final String TERMINEE = EtatPrise.TERMINEE.name();
    private static final String COMPTE_LIGNE = """
            insert into LigneComptageJpa (locataireId, priseId, denreeId, quantite, estConfirmee, compteePar, compteeLe, theorique, ecart)
            values (:locataire, :prise, :denree, :quantite, :confirmee, :par, :le, :theorique, :ecart)
            on conflict (locataireId, priseId, denreeId) do update set quantite = excluded.quantite,
              estConfirmee = excluded.estConfirmee, compteePar = excluded.compteePar, compteeLe = excluded.compteeLe,
              theorique = excluded.theorique, ecart = excluded.ecart""";
    /** Seule une prise en cours se termine ; la ligne reste verrouillée jusqu'à la validation, comme sous {@code FOR UPDATE}. */
    private static final String TERMINER = """
            update PriseJpa p set p.etat = :terminee, p.termineeLe = :le
            where p.locataireId = :locataire and p.id = :id and p.etat = :enCours""";
    private static final String GROUPE_PRISE = " group by p.id, p.siteId, p.periodiciteId, p.etat, p.commenceePar, p.commenceeLe, "
            + "p.termineeLe";
    private static final String PRISE_LUE = """
            select p.id, p.siteId, p.periodiciteId, p.etat, p.commenceePar, p.commenceeLe, p.termineeLe,
              count(case when l.quantite is not null then 1 end), count(l.denreeId),
              count(case when l.quantite is not null and l.estConfirmee = false then 1 end)
            from PriseJpa p left join LigneComptageJpa l on l.locataireId = p.locataireId and l.priseId = p.id
            where p.locataireId = :locataire""";
    private static final String PRISE = PRISE_LUE + " and p.id = :id" + GROUPE_PRISE;
    private static final String PRISE_DU_SITE = PRISE_LUE + " and p.siteId = :site and p.etat = :etat" + GROUPE_PRISE;
    private static final String DERNIERE_PRISE_TERMINEE = PRISE_DU_SITE + " order by p.termineeLe desc, p.id desc";
    private static final String PRISES_SITE = PRISE_LUE + " and p.siteId = :site" + GROUPE_PRISE + " order by p.commenceeLe desc, p.id desc";
    private static final String COMPTE_PRISES = "select count(*) from PriseJpa p where p.locataireId = :locataire and p.siteId = :site";
    private static final String LIGNES = """
            select l.denreeId, l.quantite, l.estConfirmee, l.compteePar, l.compteeLe, l.theorique from LigneComptageJpa l
            where l.locataireId = :locataire and l.priseId = :prise order by l.denreeId""";
    /** Dernier compte terminé de chaque denrée, par site ({@code DISTINCT ON} remplacé par le rang dans le groupe). */
    private static final String DERNIERS_COMPTAGES = """
            select r.siteId, r.denreeId, r.quantite, r.termineeLe, r.theorique from (
              select p.siteId as siteId, l.denreeId as denreeId, l.quantite as quantite, p.termineeLe as termineeLe,
                l.theorique as theorique,
                row_number() over (partition by p.siteId, l.denreeId order by p.termineeLe desc, p.id desc) as rang
              from LigneComptageJpa l join PriseJpa p on p.locataireId = l.locataireId and p.id = l.priseId
              where l.locataireId = :locataire and p.siteId in (:sites) and p.etat = :terminee
                and l.quantite is not null and l.theorique is not null) r
            where r.rang = 1 order by r.siteId, r.denreeId""";

    private final EntityManager entites;
    private final PorteeLocataire portee;

    public PriseInventaireRepositoryAdaptateur(EntityManager entites, PorteeLocataire portee) {
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PriseInventaire> charger(LocataireId locataire, PriseId prise) {
        return prise(locataire, prise).map(lue -> {
            Map<DenreeId, LigneComptage> lignes = new LinkedHashMap<>();
            lignesLues(locataire, prise).forEach(ligne -> lignes.put(new DenreeId((UUID) ligne[0]), ligneComptage(ligne)));
            return new PriseInventaire(locataire, prise, new PriseInventaire.Entete(new SiteId(lue.siteId()),
                    new PeriodiciteId(lue.periodiciteId()), new Acteur(lue.commenceePar()), lue.commenceeLe()), lue.etat(),
                    lue.termineeLe(), lignes);
        });
    }

    @Override
    @Transactional
    public void ajouter(PriseInventaire prise) {
        portee.appliquer(prise.locataire());
        PriseJpa entete = InventairePersistanceMappeur.entite(prise);
        try {
            entites.persist(entete);
            entites.flush();
        } catch (PersistenceException refus) {
            throw ViolationUnicite.traduire(refus, PriseDejaEnCours::new);
        }
        entites.detach(entete);
        List<LigneComptageJpa> lignes = InventairePersistanceMappeur.lignes(prise);
        lignes.forEach(entites::persist);
        entites.flush();
        lignes.forEach(entites::detach);
    }

    @Override
    @Transactional
    public void enregistrerLigne(PriseInventaire prise, DenreeId denree) {
        portee.appliquer(prise.locataire());
        LigneComptage ligne = prise.ligne(denree).orElseThrow();
        Comptage compte = ligne.comptage().orElseThrow();
        Ecart ecart = ligne.ecartConstate().orElseThrow();
        entites.createQuery(COMPTE_LIGNE).setParameter("locataire", prise.locataire().valeur()).setParameter("prise", prise.id().valeur())
                .setParameter("denree", denree.valeur()).setParameter("quantite", compte.quantite())
                .setParameter("confirmee", compte.estConfirme()).setParameter("par", compte.par().sujet()).setParameter("le", compte.le())
                .setParameter("theorique", ecart.theorique()).setParameter("ecart", ecart.quantite()).executeUpdate();
    }

    @Override
    @Transactional
    public void enregistrerTerminaison(PriseInventaire prise) {
        portee.appliquer(prise.locataire());
        int terminees = entites.createQuery(TERMINER).setParameter("terminee", TERMINEE).setParameter("enCours", EN_COURS)
                .setParameter("le", prise.termineeLe().orElseThrow()).setParameter("locataire", prise.locataire().valeur())
                .setParameter("id", prise.id().valeur()).executeUpdate();
        if (terminees == 0) {
            throw new PriseTerminee();
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Page<PriseLueVue> prises(LocataireId locataire, SiteId site, Pagination pagination) {
        portee.appliquer(locataire);
        long total = entites.createQuery(COMPTE_PRISES, Long.class).setParameter("locataire", locataire.valeur())
                .setParameter("site", site.valeur()).getSingleResult();
        List<PriseLueVue> elements = entites.createQuery(PRISES_SITE, Object[].class).setParameter("locataire", locataire.valeur())
                .setParameter("site", site.valeur()).setFirstResult(pagination.decalage()).setMaxResults(pagination.taille())
                .getResultList().stream().map(PriseInventaireRepositoryAdaptateur::prise).toList();
        return new Page<>(elements, pagination.page(), pagination.taille(), total);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PriseLueVue> prise(LocataireId locataire, PriseId prise) {
        portee.appliquer(locataire);
        return entites.createQuery(PRISE, Object[].class).setParameter("locataire", locataire.valeur()).setParameter("id", prise.valeur())
                .getResultList().stream().findFirst().map(PriseInventaireRepositoryAdaptateur::prise);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PriseLueVue> enCours(LocataireId locataire, SiteId site) {
        return priseDuSite(PRISE_DU_SITE, locataire, site, EN_COURS);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PriseLueVue> derniereTerminee(LocataireId locataire, SiteId site) {
        return priseDuSite(DERNIERE_PRISE_TERMINEE, locataire, site, TERMINEE);
    }

    @Override
    @Transactional(readOnly = true)
    @ReferentielBorne
    public List<LigneLueVue> lignes(LocataireId locataire, PriseId prise) {
        portee.appliquer(locataire);
        return lignesLues(locataire, prise).stream().map(ligne -> new LigneLueVue((UUID) ligne[0],
                Optional.ofNullable((BigDecimal) ligne[1]), (Boolean) ligne[2], Optional.ofNullable((BigDecimal) ligne[5]))).toList();
    }

    @Override
    @Transactional(readOnly = true)
    @ReferentielBorne
    public List<DernierComptageVue> derniersComptages(LocataireId locataire, SiteId site) {
        return derniersComptagesDesSites(locataire, Set.of(site)).getOrDefault(site, List.of());
    }

    @Override
    @Transactional(readOnly = true)
    @LectureComposeeBornee(borne = "≤ 200 sites ; par site, ≤ 6 000 derniers comptes (catalogue)")
    public Map<SiteId, List<DernierComptageVue>> derniersComptagesDesSites(LocataireId locataire, Set<SiteId> sites) {
        if (sites.isEmpty()) {
            return Map.of();
        }
        portee.appliquer(locataire);
        return LignesParSiteMappeur.regrouper(entites.createQuery(DERNIERS_COMPTAGES, Object[].class)
                .setParameter("locataire", locataire.valeur()).setParameter("sites", LignesParSiteMappeur.identifiants(sites))
                .setParameter("terminee", TERMINEE).getResultList().stream()
                .map(ligne -> Map.entry(LignesParSiteMappeur.site(ligne[0]), new DernierComptageVue((UUID) ligne[1],
                        (BigDecimal) ligne[2], (Instant) ligne[3], (BigDecimal) ligne[4]))).toList());
    }

    private List<Object[]> lignesLues(LocataireId locataire, PriseId prise) {
        return entites.createQuery(LIGNES, Object[].class).setParameter("locataire", locataire.valeur())
                .setParameter("prise", prise.valeur()).getResultList();
    }

    private Optional<PriseLueVue> priseDuSite(String requete, LocataireId locataire, SiteId site, String etat) {
        portee.appliquer(locataire);
        return entites.createQuery(requete, Object[].class).setParameter("locataire", locataire.valeur())
                .setParameter("site", site.valeur()).setParameter("etat", etat).setMaxResults(1).getResultList().stream().findFirst()
                .map(PriseInventaireRepositoryAdaptateur::prise);
    }

    private static PriseLueVue prise(Object[] ligne) {
        return new PriseLueVue((UUID) ligne[0], (UUID) ligne[1], (UUID) ligne[2], EtatPrise.valueOf((String) ligne[3]), (String) ligne[4],
                (Instant) ligne[5], Optional.ofNullable((Instant) ligne[6]), new PriseLueVue.Decompte(((Number) ligne[7]).longValue(),
                ((Number) ligne[8]).longValue(), ((Number) ligne[9]).longValue()));
    }

    private static LigneComptage ligneComptage(Object[] ligne) {
        DenreeId denree = new DenreeId((UUID) ligne[0]);
        Optional<BigDecimal> quantite = Optional.ofNullable((BigDecimal) ligne[1]);
        Optional<Comptage> comptage = quantite.map(valeur -> new Comptage(valeur, (Boolean) ligne[2], new Acteur((String) ligne[3]),
                (Instant) ligne[4]));
        Optional<BigDecimal> theorique = Optional.ofNullable((BigDecimal) ligne[5]);
        return new LigneComptage(denree, comptage, comptage.flatMap(compte -> theorique.map(valeur -> new Ecart(compte.quantite(), valeur))));
    }
}
