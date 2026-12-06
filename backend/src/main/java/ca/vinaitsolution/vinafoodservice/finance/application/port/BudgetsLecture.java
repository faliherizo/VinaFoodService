package ca.vinaitsolution.vinafoodservice.finance.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.critere.CriteresBudgets;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.BudgetDetailVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.BudgetExerciceVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.BudgetVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ParametresBudgetVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.BudgetId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Exercice;

import java.util.List;
import java.util.Optional;

/** Lectures des budgets (VF-22 ; ADR 0003) : listes paginées, détail, budgets d'un exercice et seuils du tenant. */
public interface BudgetsLecture {

    /** Budgets filtrés, du plus récent exercice au plus ancien, puis par site. */
    Page<BudgetVue> budgets(LocataireId locataire, CriteresBudgets criteres, Pagination pagination);

    Optional<BudgetDetailVue> budget(LocataireId locataire, BudgetId budget);

    /** Un budget au plus par site : au plus autant que de sites (≤ 200). */
    @LectureComposeeBornee(borne = "≤ 200 sites ; deux requêtes, budgets puis montants approuvés (≤ 200 × 12)")
    List<BudgetExerciceVue> budgetsExercice(LocataireId locataire, Exercice exercice);

    Optional<ParametresBudgetVue> parametres(LocataireId locataire);
}
