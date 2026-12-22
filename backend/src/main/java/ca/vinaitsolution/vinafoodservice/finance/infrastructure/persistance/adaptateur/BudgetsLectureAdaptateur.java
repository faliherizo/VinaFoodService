package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.finance.application.critere.CriteresBudgets;
import ca.vinaitsolution.vinafoodservice.finance.application.port.BudgetsLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.BudgetDetailVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.BudgetExerciceVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.BudgetVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ParametresBudgetVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.PrestataireSiteFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ParametresBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.BudgetRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.ParametresBudgetRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.BudgetId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.EtatBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Exercice;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.RepartitionBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.mappeur.BudgetsPersistanceMappeur;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Lectures des budgets (HQL, ADR 0003, 0189) dans la portée du tenant ; le détail relit l'agrégat. Les filtres facultatifs passent
 * par un drapeau ({@code :tousSites = true or …}) : un seul texte de requête, paramètres toujours liés.
 */
@Component
public class BudgetsLectureAdaptateur implements BudgetsLecture {

    /** Identifiant qui ne désigne aucun site : remplit une liste vide sans élargir le filtre. */
    static final UUID AUCUN = new UUID(0, 0);

    private static final String FILTRE_BUDGETS = """
             from BudgetJpa b
            join RevisionBudgetJpa r on r.locataireId = b.locataireId and r.budgetId = b.id and r.numero = b.revisionCourante
            where b.locataireId = :locataire and (:tousExercices = true or b.exercice = :exercice)
            and (:tousSites = true or b.siteId in (:sites)) and (:toutePortee = true or b.siteId in (:portee))
            and (:tousEtats = true or (case when r.approuveeLe is not null then true else false end) = :approuve)""";
    private static final String NOMBRE_BUDGETS = "select count(*)" + FILTRE_BUDGETS;
    private static final String BUDGETS = """
            select b.id, b.siteId, b.prestataireId, b.prestataireNom, b.exercice, b.devise, b.revisionCourante, b.version,
                   case when r.approuveeLe is not null then true else false end, r.montantAnnuel,
                   (select max(a.numero) from RevisionBudgetJpa a where a.locataireId = b.locataireId and a.budgetId = b.id
                    and a.approuveeLe is not null),
                   b.periodeDu, b.periodeAu""" + FILTRE_BUDGETS + " order by b.exercice desc, b.siteId, b.periodeDu";
    /**
     * Budgets d'un exercice et montants de leur dernière révision approuvée (aucune ligne de montant sans approbation) : l'ancienne
     * jointure latérale devient une sous-requête corrélée dans la condition de jointure.
     */
    private static final String BUDGETS_EXERCICE = """
            select b.id, b.siteId, b.prestataireId, b.prestataireNom,
                   case when exists (select c.numero from RevisionBudgetJpa c where c.locataireId = b.locataireId and c.budgetId = b.id
                                     and c.numero = b.revisionCourante and c.approuveeLe is not null) then true else false end,
                   m.mois, m.montant, b.periodeDu, b.periodeAu
            from BudgetJpa b
            left join MontantBudgetJpa m on m.locataireId = b.locataireId and m.budgetId = b.id and m.revision = (
                select max(a.numero) from RevisionBudgetJpa a where a.locataireId = b.locataireId and a.budgetId = b.id
                and a.approuveeLe is not null)
            where b.locataireId = :locataire and b.exercice = :exercice order by b.siteId, b.periodeDu, b.id, m.mois""";

    private final EntityManager entites;
    private final PorteeLocataire portee;
    private final Registres registres;

    /** Budgets et seuils du tenant, relus pour le détail et les paramètres. */
    public record Registres(BudgetRepository budgets, ParametresBudgetRepository parametres) {
    }

    public BudgetsLectureAdaptateur(EntityManager entites, PorteeLocataire portee, Registres registres) {
        this.entites = entites;
        this.portee = portee;
        this.registres = registres;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<BudgetVue> budgets(LocataireId locataire, CriteresBudgets criteres, Pagination pagination) {
        portee.appliquer(locataire);
        long total = filtrer(entites.createQuery(NOMBRE_BUDGETS, Long.class), locataire, criteres).getSingleResult();
        List<Object[]> lignes = filtrer(entites.createQuery(BUDGETS, Object[].class), locataire, criteres)
                .setFirstResult(pagination.decalage()).setMaxResults(pagination.taille()).getResultList();
        return new Page<>(lignes.stream().map(BudgetsLectureAdaptateur::budget).toList(), pagination.page(), pagination.taille(), total);
    }

    private static BudgetVue budget(Object[] colonnes) {
        boolean estApprouve = (Boolean) colonnes[8];
        return new BudgetVue((UUID) colonnes[0], new BudgetVue.Lieu((UUID) colonnes[1], "", (UUID) colonnes[2], (String) colonnes[3],
                BudgetsPersistanceMappeur.periode(colonnes[11], colonnes[12])),
                ((Number) colonnes[4]).intValue(), (estApprouve ? EtatBudget.APPROUVE : EtatBudget.BROUILLON).name(),
                new BudgetVue.Revisions(((Number) colonnes[6]).intValue(), Optional.ofNullable((Number) colonnes[10]).map(Number::intValue)),
                (BigDecimal) colonnes[9], ((String) colonnes[5]).strip(), ((Number) colonnes[7]).longValue());
    }

    private static <T> TypedQuery<T> filtrer(TypedQuery<T> requete, LocataireId locataire, CriteresBudgets criteres) {
        return requete.setParameter("locataire", locataire.valeur())
                .setParameter("tousExercices", criteres.exercice().isEmpty())
                .setParameter("exercice", criteres.exercice().map(Exercice::annee).orElse(0))
                .setParameter("tousSites", criteres.site().isEmpty())
                .setParameter("sites", List.of(criteres.site().map(SiteId::valeur).orElse(AUCUN)))
                .setParameter("toutePortee", criteres.portee().isEmpty())
                .setParameter("portee", ids(criteres.portee()))
                .setParameter("tousEtats", criteres.etat().isEmpty())
                .setParameter("approuve", criteres.etat().filter(EtatBudget.APPROUVE::equals).isPresent());
    }

    /** Sites de la portée en identifiants ; une portée absente ou vide donne une liste qui ne désigne aucun site. */
    static List<UUID> ids(Optional<Set<SiteId>> sites) {
        List<UUID> ids = sites.map(ensemble -> ensemble.stream().map(SiteId::valeur).toList()).orElse(List.of());
        return ids.isEmpty() ? List.of(AUCUN) : ids;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<BudgetDetailVue> budget(LocataireId locataire, BudgetId budget) {
        return registres.budgets().charger(locataire, budget).map(BudgetsPersistanceMappeur::detail);
    }

    @Override
    @Transactional(readOnly = true)
    @LectureComposeeBornee(borne = "≤ 200 sites ; une requête, budgets et montants approuvés (≤ 200 × 12)")
    public List<BudgetExerciceVue> budgetsExercice(LocataireId locataire, Exercice exercice) {
        portee.appliquer(locataire);
        List<Object[]> lignes = entites.createQuery(BUDGETS_EXERCICE, Object[].class).setParameter("locataire", locataire.valeur())
                .setParameter("exercice", exercice.annee()).getResultList();
        Map<UUID, List<Object[]>> parBudget = new LinkedHashMap<>();
        lignes.forEach(ligne -> parBudget.computeIfAbsent((UUID) ligne[0], id -> new ArrayList<>()).add(ligne));
        return parBudget.values().stream().map(BudgetsLectureAdaptateur::exercice).toList();
    }

    private static BudgetExerciceVue exercice(List<Object[]> lignes) {
        Object[] premiere = lignes.getFirst();
        Optional<RepartitionBudget> approuve = Optional.of(lignes).filter(toutes -> premiere[5] != null)
                .map(toutes -> new RepartitionBudget(toutes.stream().map(ligne -> (BigDecimal) ligne[6]).toList()));
        return new BudgetExerciceVue((UUID) premiere[0], (UUID) premiere[1], new PrestataireSiteFinanceVue((UUID) premiere[1],
                (UUID) premiere[2], (String) premiere[3]), Boolean.TRUE.equals(premiere[4]) ? EtatBudget.APPROUVE : EtatBudget.BROUILLON,
                approuve, BudgetsPersistanceMappeur.periode(premiere[7], premiere[8]));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ParametresBudgetVue> parametres(LocataireId locataire) {
        return registres.parametres().charger(locataire).map(BudgetsLectureAdaptateur::parametres);
    }

    private static ParametresBudgetVue parametres(ParametresBudget parametres) {
        return new ParametresBudgetVue(parametres.seuils(), parametres.revision().version().numero());
    }
}
