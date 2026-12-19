package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

/**
 * État d'une imputation budgétaire en échec dans la file de reprise (VF-41, ADR 0169) : en attente d'un essai, reprise (les écritures
 * sont inscrites) ou abandonnée après le dernier essai, jusqu'à une relance.
 */
public enum EtatReprise {
    EN_ATTENTE,
    REPRISE,
    ABANDONNEE
}
