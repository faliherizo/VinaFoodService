package ca.vinaitsolution.vinafoodservice.finance.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Qui a saisi la révision courante d'un budget ne l'approuve pas (séparation des tâches, ADR 0159) : 409. */
public class ApprobationBudgetParLAuteur extends ConflitMetier {

    public static final String CODE = "finance.budget.approbation-par-l-auteur";

    public ApprobationBudgetParLAuteur() {
        super(CODE);
    }
}
