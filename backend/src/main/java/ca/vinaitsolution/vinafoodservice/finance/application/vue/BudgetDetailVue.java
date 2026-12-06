package ca.vinaitsolution.vinafoodservice.finance.application.vue;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** Budget, montants de la révision courante et de la révision approuvée, et révisions (la plus récente d'abord). */
public record BudgetDetailVue(BudgetVue budget, List<BigDecimal> montants, Optional<List<BigDecimal>> montantsApprouves,
                              List<RevisionBudgetVue> revisions) {

    /** Révision : numéro, montant annuel, saisie et approbation. */
    public record RevisionBudgetVue(int numero, BigDecimal montantAnnuel, String saisiePar, Instant saisieLe, Optional<String> approuveePar,
                                    Optional<Instant> approuveeLe) {
    }

    public BudgetDetailVue avecSiteNom(String nom) {
        return new BudgetDetailVue(budget.avecSiteNom(nom), montants, montantsApprouves, revisions);
    }
}
