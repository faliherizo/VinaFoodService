package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

/** Consommation d'un budget au jour : écart sous le seuil d'avertissement, au-delà, au-delà du seuil critique, ou aucun budget approuvé. */
public enum StatutBudget {
    CONFORME,
    AVERTISSEMENT,
    CRITIQUE,
    SANS_BUDGET
}
