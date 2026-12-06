package ca.vinaitsolution.vinafoodservice.finance.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Seule une révision en brouillon s'approuve : 409. */
public class TransitionBudgetInvalide extends ConflitMetier {

    public static final String CODE = "finance.budget.transition-invalide";

    public TransitionBudgetInvalide() {
        super(CODE);
    }
}
