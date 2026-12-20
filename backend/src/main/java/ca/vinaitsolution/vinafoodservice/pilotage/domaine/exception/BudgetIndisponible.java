package ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;

/**
 * Aucun budget approuvé pour l'exercice du jour sur les sites comptés (VF-52) : l'indicateur « Budget » s'annonce indisponible avec
 * ce motif plutôt que d'afficher un zéro.
 */
public class BudgetIndisponible extends RegleMetierViolee {

    public static final String CODE = "pilotage.indicateur.budget-absent";

    public BudgetIndisponible() {
        super(CODE);
    }
}
