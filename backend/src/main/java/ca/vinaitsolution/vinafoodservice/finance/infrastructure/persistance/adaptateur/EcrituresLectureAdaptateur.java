package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.finance.application.critere.CriteresEcritures;
import ca.vinaitsolution.vinafoodservice.finance.application.critere.CriteresFenetre;
import ca.vinaitsolution.vinafoodservice.finance.application.port.EcrituresLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.CompteAPayerVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ConversionVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.CumulJourVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.CumulSiteJourVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.CumulSiteVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.EcritureVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.PrevisionnelSaisiVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureEcriture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SemaineIso;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Lectures du journal financier (HQL agrégé et paginé, ADR 0003, 0189) dans la portée du tenant. */
@Component
public class EcrituresLectureAdaptateur implements EcrituresLecture {

    private static final String FENETRE = """
             from EcritureJpa e where e.locataireId = :locataire and e.dateEffet between :du and :au and e.siteId in (:sites)""";
    private static final String CUMULS_PAR_SITE = "select e.siteId, e.nature, sum(e.montant)" + FENETRE + " group by e.siteId, e.nature";
    private static final String CUMULS_PAR_JOUR = "select e.dateEffet, e.nature, sum(e.montant)" + FENETRE
            + " group by e.dateEffet, e.nature";
    private static final String CUMULS_PAR_SITE_ET_JOUR = "select e.siteId, e.dateEffet, e.nature, sum(e.montant)" + FENETRE
            + " group by e.siteId, e.dateEffet, e.nature order by e.siteId, e.dateEffet";
    private static final String FILTRE_ECRITURES = """
             where e.locataireId = :locataire and e.dateEffet between :du and :au and (:tousSites = true or e.siteId = :site)
            and (:toutePortee = true or e.siteId in (:portee)) and (:toutesNatures = true or e.nature = :nature)""";
    private static final String NOMBRE_ECRITURES = "select count(*) from EcritureJpa e" + FILTRE_ECRITURES;
    /** Montant d'origine d'une facture : somme de ses lignes dans sa devise, arrondies au cent une à une. */
    private static final String MONTANT_ORIGINE = """
            (select sum(round(l.quantite * l.prix, 2)) from LigneFactureJpa l where l.locataireId = f.locataireId
             and l.factureId = f.id)""";
    /**
     * Écritures, et la conversion de la facture étrangère qui les a fait naître (devise, montant d'origine, taux, date d'effet) :
     * l'ancienne jointure latérale devient une jointure externe sur la facture étrangère et une sous-requête corrélée.
     */
    private static final String ECRITURES = "select e.id, e.siteId, e.dateEffet, e.nature, e.montant, e.devise, e.source, e.reference, "
            + "e.inscriteLe, f.devise, " + MONTANT_ORIGINE + ", f.taux, f.tauxDateEffet from EcritureJpa e "
            + "left join FactureJpa f on f.locataireId = e.locataireId and f.id = e.factureId and f.devise <> f.deviseTenue"
            + FILTRE_ECRITURES + " order by e.dateEffet desc, e.inscriteLe desc, e.id";
    private static final String FILTRE_COMPTES = """
             from FactureJpa f where f.locataireId = :locataire and f.dateFacture between :du and :au
            and (:tousSites = true or f.siteId = :site) and (:toutePortee = true or f.siteId in (:portee))""";
    private static final String NOMBRE_COMPTES = "select count(*)" + FILTRE_COMPTES;
    /** Comptes à payer dans la devise de tenue ; pour une facture étrangère, sa devise, son montant d'origine, le taux et sa date. */
    private static final String COMPTES = """
            select f.id, f.numero, f.dateFacture, f.fournisseurNom, f.siteId, f.deviseTenue,
                   (select sum(l.montantTenue) from LigneFactureJpa l where l.locataireId = f.locataireId and l.factureId = f.id),
                   (select sum(d.montant) from EcritureJpa d where d.locataireId = f.locataireId and d.factureId = f.id
                    and d.nature = 'DEBOURS'),
                   f.devise, """ + MONTANT_ORIGINE + ", f.taux, f.tauxDateEffet" + FILTRE_COMPTES + " order by f.dateFacture desc, f.numero";
    private static final String DERNIERE_ECRITURE = "select max(e.dateEffet) from EcritureJpa e where e.locataireId = :locataire";
    /** Dernière saisie par site et semaine : l'ancien {@code DISTINCT ON} devient un rang par groupe ({@code row_number}). */
    private static final String PREVISIONNELS = """
            select p.siteId, p.semaine, p.montant from (
                select s.siteId as siteId, s.lundi as lundi, s.semaine as semaine, s.montant as montant,
                       row_number() over (partition by s.siteId, s.lundi order by s.saisiLe desc) as rang
                from PrevisionnelSaisiJpa s
                where s.locataireId = :locataire and s.siteId in (:sites) and s.lundi between :du and :au) p
            where p.rang = 1 order by p.siteId, p.lundi""";

    private final EntityManager entites;
    private final PorteeLocataire portee;

    public EcrituresLectureAdaptateur(EntityManager entites, PorteeLocataire portee) {
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    @LectureComposeeBornee(borne = "≤ 200 sites × 5 natures ; une requête agrégée")
    public List<CumulSiteVue> cumulsParSite(LocataireId locataire, CriteresFenetre fenetre) {
        return fenetre(CUMULS_PAR_SITE, locataire, fenetre).stream()
                .map(colonnes -> new CumulSiteVue((UUID) colonnes[0], NatureEcriture.valueOf((String) colonnes[1]), (BigDecimal) colonnes[2]))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    @LectureComposeeBornee(borne = "≤ 366 jours × 5 natures ; une requête agrégée")
    public List<CumulJourVue> cumulsParJour(LocataireId locataire, CriteresFenetre fenetre) {
        return fenetre(CUMULS_PAR_JOUR, locataire, fenetre).stream()
                .map(colonnes -> new CumulJourVue((LocalDate) colonnes[0], NatureEcriture.valueOf((String) colonnes[1]),
                        (BigDecimal) colonnes[2]))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    @LectureComposeeBornee(borne = "≤ 200 sites × 366 jours × 5 natures ; une requête agrégée")
    public List<CumulSiteJourVue> cumulsParSiteEtJour(LocataireId locataire, CriteresFenetre fenetre) {
        return fenetre(CUMULS_PAR_SITE_ET_JOUR, locataire, fenetre).stream()
                .map(colonnes -> new CumulSiteJourVue((UUID) colonnes[0], (LocalDate) colonnes[1], NatureEcriture.valueOf((String) colonnes[2]),
                        (BigDecimal) colonnes[3]))
                .toList();
    }

    private List<Object[]> fenetre(String requete, LocataireId locataire, CriteresFenetre fenetre) {
        portee.appliquer(locataire);
        return entites.createQuery(requete, Object[].class).setParameter("locataire", locataire.valeur()).setParameter("du", fenetre.du())
                .setParameter("au", fenetre.au()).setParameter("sites", BudgetsLectureAdaptateur.ids(Optional.of(fenetre.sites())))
                .getResultList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<EcritureVue> ecritures(LocataireId locataire, CriteresEcritures criteres, Pagination pagination) {
        portee.appliquer(locataire);
        long total = natures(filtrer(entites.createQuery(NOMBRE_ECRITURES, Long.class), locataire, criteres), criteres).getSingleResult();
        List<Object[]> lignes = natures(filtrer(entites.createQuery(ECRITURES, Object[].class), locataire, criteres), criteres)
                .setFirstResult(pagination.decalage()).setMaxResults(pagination.taille()).getResultList();
        return new Page<>(lignes.stream().map(EcrituresLectureAdaptateur::ecriture).toList(), pagination.page(), pagination.taille(), total);
    }

    private static <T> TypedQuery<T> natures(TypedQuery<T> requete, CriteresEcritures criteres) {
        return requete.setParameter("toutesNatures", criteres.nature().isEmpty())
                .setParameter("nature", criteres.nature().map(NatureEcriture::name).orElse(""));
    }

    private static EcritureVue ecriture(Object[] colonnes) {
        return new EcritureVue((UUID) colonnes[0], new EcritureVue.Lieu((UUID) colonnes[1], ""), (LocalDate) colonnes[2],
                new EcritureVue.Montant((String) colonnes[3], (BigDecimal) colonnes[4], ((String) colonnes[5]).strip()),
                new EcritureVue.Origine((String) colonnes[6], (String) colonnes[7]), (Instant) colonnes[8], conversion(colonnes, 9));
    }

    /** Conversion lue à partir de cette colonne (devise, montant d'origine, taux, date d'effet) ; absente sans devise d'origine. */
    private static Optional<ConversionVue> conversion(Object[] colonnes, int premiere) {
        return Optional.ofNullable((String) colonnes[premiere]).map(devise -> new ConversionVue(devise.strip(),
                (BigDecimal) colonnes[premiere + 1], TauxChangeAdaptateur.sansZerosInutiles((BigDecimal) colonnes[premiere + 2]),
                (LocalDate) colonnes[premiere + 3]));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CompteAPayerVue> comptesAPayer(LocataireId locataire, CriteresEcritures criteres, Pagination pagination) {
        portee.appliquer(locataire);
        long total = filtrer(entites.createQuery(NOMBRE_COMPTES, Long.class), locataire, criteres).getSingleResult();
        List<Object[]> lignes = filtrer(entites.createQuery(COMPTES, Object[].class), locataire, criteres)
                .setFirstResult(pagination.decalage()).setMaxResults(pagination.taille()).getResultList();
        return new Page<>(lignes.stream().map(EcrituresLectureAdaptateur::compte).toList(), pagination.page(), pagination.taille(), total);
    }

    private static CompteAPayerVue compte(Object[] colonnes) {
        String deviseTenue = ((String) colonnes[5]).strip();
        BigDecimal debourse = colonnes[7] == null ? BigDecimal.ZERO : (BigDecimal) colonnes[7];
        return new CompteAPayerVue((UUID) colonnes[0], new CompteAPayerVue.Piece((String) colonnes[1], (LocalDate) colonnes[2],
                (String) colonnes[3]), new EcritureVue.Lieu((UUID) colonnes[4], ""), (BigDecimal) colonnes[6], debourse, deviseTenue,
                conversion(colonnes, 8).filter(trouvee -> !trouvee.devise().equals(deviseTenue)));
    }

    private static <T> TypedQuery<T> filtrer(TypedQuery<T> requete, LocataireId locataire, CriteresEcritures criteres) {
        return requete.setParameter("locataire", locataire.valeur()).setParameter("du", criteres.exercice().du())
                .setParameter("au", criteres.exercice().au())
                .setParameter("tousSites", criteres.site().isEmpty())
                .setParameter("site", criteres.site().map(SiteId::valeur).orElse(BudgetsLectureAdaptateur.AUCUN))
                .setParameter("toutePortee", criteres.portee().isEmpty())
                .setParameter("portee", BudgetsLectureAdaptateur.ids(criteres.portee()));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<LocalDate> derniereEcriture(LocataireId locataire) {
        portee.appliquer(locataire);
        return Optional.ofNullable(entites.createQuery(DERNIERE_ECRITURE, LocalDate.class).setParameter("locataire", locataire.valeur())
                .getSingleResult());
    }

    @Override
    @Transactional(readOnly = true)
    @LectureComposeeBornee(borne = "≤ 20 sites × 6 semaines ; une requête")
    public List<PrevisionnelSaisiVue> previsionnels(LocataireId locataire, CriteresFenetre fenetre) {
        portee.appliquer(locataire);
        return entites.createQuery(PREVISIONNELS, Object[].class).setParameter("locataire", locataire.valeur())
                .setParameter("sites", BudgetsLectureAdaptateur.ids(Optional.of(fenetre.sites()))).setParameter("du", fenetre.du())
                .setParameter("au", fenetre.au()).getResultList().stream()
                .map(colonnes -> new PrevisionnelSaisiVue((UUID) colonnes[0], SemaineIso.lire((String) colonnes[1]),
                        (BigDecimal) colonnes[2])).toList();
    }
}
