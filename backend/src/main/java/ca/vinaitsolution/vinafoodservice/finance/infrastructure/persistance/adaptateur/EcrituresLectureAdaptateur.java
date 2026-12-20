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
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.sql.BudgetsSql;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Lectures du journal financier (requêtes natives agrégées et paginées, ADR 0003) dans la portée du tenant. */
@Component
public class EcrituresLectureAdaptateur implements EcrituresLecture {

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
        return fenetre(BudgetsSql.CUMULS_PAR_SITE, locataire, fenetre).stream().map(Object[].class::cast)
                .map(colonnes -> new CumulSiteVue((UUID) colonnes[0], NatureEcriture.valueOf((String) colonnes[1]), (BigDecimal) colonnes[2]))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    @LectureComposeeBornee(borne = "≤ 366 jours × 5 natures ; une requête agrégée")
    public List<CumulJourVue> cumulsParJour(LocataireId locataire, CriteresFenetre fenetre) {
        return fenetre(BudgetsSql.CUMULS_PAR_JOUR, locataire, fenetre).stream().map(Object[].class::cast)
                .map(colonnes -> new CumulJourVue((LocalDate) colonnes[0], NatureEcriture.valueOf((String) colonnes[1]),
                        (BigDecimal) colonnes[2]))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    @LectureComposeeBornee(borne = "≤ 200 sites × 366 jours × 5 natures ; une requête agrégée")
    public List<CumulSiteJourVue> cumulsParSiteEtJour(LocataireId locataire, CriteresFenetre fenetre) {
        return fenetre(BudgetsSql.CUMULS_PAR_SITE_ET_JOUR, locataire, fenetre).stream().map(Object[].class::cast)
                .map(colonnes -> new CumulSiteJourVue((UUID) colonnes[0], (LocalDate) colonnes[1], NatureEcriture.valueOf((String) colonnes[2]),
                        (BigDecimal) colonnes[3]))
                .toList();
    }

    private List<?> fenetre(String requete, LocataireId locataire, CriteresFenetre fenetre) {
        portee.appliquer(locataire);
        return entites.createNativeQuery(requete).setParameter("locataire", locataire.valeur()).setParameter("du", fenetre.du())
                .setParameter("au", fenetre.au()).setParameter("sites", BudgetsLectureAdaptateur.ids(Optional.of(fenetre.sites())))
                .getResultList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<EcritureVue> ecritures(LocataireId locataire, CriteresEcritures criteres, Pagination pagination) {
        portee.appliquer(locataire);
        long total = ((Number) filtrer(entites.createNativeQuery(BudgetsSql.NOMBRE_ECRITURES), locataire, criteres)
                .setParameter("toutesNatures", criteres.nature().isEmpty())
                .setParameter("nature", criteres.nature().map(NatureEcriture::name).orElse("")).getSingleResult()).longValue();
        List<?> lignes = filtrer(entites.createNativeQuery(BudgetsSql.ECRITURES), locataire, criteres)
                .setParameter("toutesNatures", criteres.nature().isEmpty())
                .setParameter("nature", criteres.nature().map(NatureEcriture::name).orElse(""))
                .setParameter("taille", pagination.taille()).setParameter("decalage", pagination.decalage()).getResultList();
        return new Page<>(lignes.stream().map(Object[].class::cast).map(EcrituresLectureAdaptateur::ecriture).toList(), pagination.page(),
                pagination.taille(), total);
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
        long total = ((Number) filtrer(entites.createNativeQuery(BudgetsSql.NOMBRE_COMPTES), locataire, criteres).getSingleResult())
                .longValue();
        List<?> lignes = filtrer(entites.createNativeQuery(BudgetsSql.COMPTES), locataire, criteres)
                .setParameter("taille", pagination.taille()).setParameter("decalage", pagination.decalage()).getResultList();
        return new Page<>(lignes.stream().map(Object[].class::cast).map(EcrituresLectureAdaptateur::compte).toList(), pagination.page(),
                pagination.taille(), total);
    }

    private static CompteAPayerVue compte(Object[] colonnes) {
        return new CompteAPayerVue((UUID) colonnes[0], new CompteAPayerVue.Piece((String) colonnes[1], (LocalDate) colonnes[2],
                (String) colonnes[3]), new EcritureVue.Lieu((UUID) colonnes[4], ""), (BigDecimal) colonnes[6], (BigDecimal) colonnes[7],
                ((String) colonnes[5]).strip(), conversion(colonnes, 8).filter(trouvee -> !trouvee.devise().equals(((String) colonnes[5]).strip())));
    }

    private static Query filtrer(Query requete, LocataireId locataire, CriteresEcritures criteres) {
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
        return Optional.ofNullable((LocalDate) entites.createNativeQuery(BudgetsSql.DERNIERE_ECRITURE)
                .setParameter("locataire", locataire.valeur()).getSingleResult());
    }

    @Override
    @Transactional(readOnly = true)
    @LectureComposeeBornee(borne = "≤ 20 sites × 6 semaines ; une requête")
    public List<PrevisionnelSaisiVue> previsionnels(LocataireId locataire, CriteresFenetre fenetre) {
        portee.appliquer(locataire);
        List<?> lignes = entites.createNativeQuery(BudgetsSql.PREVISIONNELS).setParameter("locataire", locataire.valeur())
                .setParameter("sites", BudgetsLectureAdaptateur.ids(Optional.of(fenetre.sites()))).setParameter("du", fenetre.du())
                .setParameter("au", fenetre.au()).getResultList();
        return lignes.stream().map(Object[].class::cast).map(colonnes -> new PrevisionnelSaisiVue((UUID) colonnes[0],
                SemaineIso.lire((String) colonnes[1]), (BigDecimal) colonnes[2])).toList();
    }
}
