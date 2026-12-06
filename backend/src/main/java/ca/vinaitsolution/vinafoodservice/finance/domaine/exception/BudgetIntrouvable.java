package ca.vinaitsolution.vinafoodservice.finance.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Budget absent du tenant ou d'un site hors de la portée de la personne : 404. */
public class BudgetIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "finance.budget.introuvable";

    public BudgetIntrouvable() {
        super(CODE);
    }
}
