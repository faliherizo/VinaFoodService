package ca.vinaitsolution.vinafoodservice.finance.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.critere.CriteresBudgets;
import ca.vinaitsolution.vinafoodservice.finance.application.port.BudgetsLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.port.EcrituresLecture;

import java.util.Optional;

/**
 * Pièces tenues dans la devise de tenue (ADR 0172) : un budget ou une écriture du journal. Dès qu'il en existe une, la devise de
 * tenue ne change plus.
 */
public record PiecesComptables(BudgetsLecture budgets, EcrituresLecture ecritures) {

    private static final Pagination UNE = new Pagination(1, 1);

    public boolean existent(LocataireId locataire) {
        return ecritures.derniereEcriture(locataire).isPresent() || budgets.budgets(locataire, CriteresBudgets.pourControleInterne(Optional.empty(),
                Optional.empty(), Optional.empty(), Optional.empty()), UNE).total() > 0;
    }
}
