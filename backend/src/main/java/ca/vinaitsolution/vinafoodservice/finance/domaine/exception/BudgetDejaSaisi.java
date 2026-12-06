package ca.vinaitsolution.vinafoodservice.finance.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Un site n'a qu'un budget par exercice : on le révise plutôt que d'en saisir un second (409). */
public class BudgetDejaSaisi extends ConflitMetier {

    public static final String CODE = "finance.budget.deja-saisi";

    public BudgetDejaSaisi() {
        super(CODE);
    }
}
